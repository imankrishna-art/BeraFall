package dev.ankanbera.berafall.accessibility

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.view.Display
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlin.math.max

/**
 * Captures on-demand screenshots via AccessibilityService.takeScreenshot() (API 30+).
 * Hides the floating pointer/highlight overlay before capture and restores after.
 * Returns null on FLAG_SECURE windows (e.g. banking/payment screens).
 */
object ScreenshotHelper {

    private const val MAX_LONG_EDGE_PX = 1024
    private const val JPEG_QUALITY = 80

    suspend fun captureJpeg(
        service: AccessibilityService,
        beforeCaptureHideOverlay: suspend () -> Unit,
        afterCaptureShowOverlay: () -> Unit
    ): ByteArray? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        beforeCaptureHideOverlay()
        return try {
            suspendCancellableCoroutine { cont ->
                service.takeScreenshot(
                    Display.DEFAULT_DISPLAY,
                    service.mainExecutor,
                    object : AccessibilityService.TakeScreenshotCallback {
                        override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                            val jpegBytes = runCatching {
                                val hwBitmap = Bitmap.wrapHardwareBuffer(
                                    result.hardwareBuffer,
                                    result.colorSpace
                                )
                                try {
                                    hwBitmap?.let { encodeScaledJpeg(it) }
                                } finally {
                                    hwBitmap?.recycle()
                                }
                            }.getOrNull()
                            result.hardwareBuffer.close()
                            if (cont.isActive) cont.resume(jpegBytes)
                        }

                        override fun onFailure(errorCode: Int) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                )
            }
        } finally {
            afterCaptureShowOverlay()
        }
    }

    private fun encodeScaledJpeg(hardwareBitmap: Bitmap): ByteArray? {
        val soft = hardwareBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return null
        val longEdge = max(soft.width, soft.height)
        val scaled = if (longEdge > MAX_LONG_EDGE_PX) {
            val factor = MAX_LONG_EDGE_PX.toFloat() / longEdge.toFloat()
            val targetW = (soft.width * factor).toInt().coerceAtLeast(1)
            val targetH = (soft.height * factor).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(soft, targetW, targetH, true).also {
                if (it !== soft) soft.recycle()
            }
        } else {
            soft
        }
        return try {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        } finally {
            scaled.recycle()
        }
    }
}
