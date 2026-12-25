package dev.ankanbera.berafall.overlay

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import dev.ankanbera.berafall.core.model.ScreenBounds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Manages BeraFall's draggable floating bubble + non-touchable pointer/highlight overlay
 * using WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY (NO SYSTEM_ALERT_WINDOW needed).
 */
class OverlayController(
    private val service: AccessibilityService,
    private val onBubbleTap: () -> Unit = {},
    private val onStopRequested: () -> Unit = {},
    private val onConfirmApproved: () -> Unit = {},
    private val onConfirmCancelled: () -> Unit = {},
    private val onHandoverDismissed: () -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = service.getSystemService(WindowManager::class.java)

    private val _bubbleState = MutableStateFlow<FloatingBubbleState>(FloatingBubbleState.Hidden)
    val bubbleState: StateFlow<FloatingBubbleState> = _bubbleState.asStateFlow()

    private val _pointerState = MutableStateFlow(PointerHighlightState())
    val pointerState: StateFlow<PointerHighlightState> = _pointerState.asStateFlow()

    private var bubbleView: BubbleOverlayView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var pointerView: PointerHighlightView? = null
    private var attached = false

    fun attach() {
        runOnMain {
            if (attached) return@runOnMain
            val dm = service.resources.displayMetrics
            val pView = PointerHighlightView(service)
            val pParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }

            val bParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(16)
                y = (dm.heightPixels * 0.22f).toInt()
            }

            val bView = BubbleOverlayView(
                context = service,
                onDragBy = { dx, dy -> moveBubbleBy(dx, dy) },
                onDragEnd = { clampBubbleInsideScreen() },
                onBubbleTap = onBubbleTap,
                onStopClick = onStopRequested,
                onConfirmClick = onConfirmApproved,
                onCancelConfirmClick = onConfirmCancelled,
                onDismissHandoverClick = onHandoverDismissed
            )

            runCatching {
                windowManager.addView(pView, pParams)
                windowManager.addView(bView, bParams)
                pointerView = pView
                bubbleView = bView
                bubbleParams = bParams
                attached = true
                bView.render(_bubbleState.value)
                pView.applyState(_pointerState.value)
            }
        }
    }

    fun detach() {
        runOnMain {
            bubbleView?.let { runCatching { windowManager.removeView(it) } }
            pointerView?.let { runCatching { windowManager.removeView(it) } }
            bubbleView = null
            pointerView = null
            bubbleParams = null
            attached = false
        }
    }

    fun updateBubbleState(state: FloatingBubbleState) {
        _bubbleState.value = state
        runOnMain {
            if (!attached && state != FloatingBubbleState.Hidden) attach()
            bubbleView?.render(state)
            clampBubbleInsideScreen()
        }
    }

    fun updatePointer(state: PointerHighlightState) {
        _pointerState.value = state
        runOnMain {
            if (!attached && state.visible) attach()
            pointerView?.applyState(state)
        }
    }

    fun showHighlight(bounds: ScreenBounds, label: String) {
        updatePointer(
            PointerHighlightState(
                visible = true,
                pointerX = bounds.centerX.toFloat(),
                pointerY = bounds.centerY.toFloat(),
                highlightBounds = bounds,
                highlightLabel = label
            )
        )
    }

    fun clearPointerAndHighlight() {
        updatePointer(PointerHighlightState(visible = false))
    }

    /**
     * Shows a quick demo of the Sky Blue glowing pointer + "দেখিয়ে দাও" highlight ring
     * so ANKAN can inspect the overlay immediately after enabling Accessibility.
     */
    fun showOverlayDemo() {
        val dm = service.resources.displayMetrics
        val cx = dm.widthPixels / 2
        val cy = (dm.heightPixels * 0.55f).toInt()
        val demoBounds = ScreenBounds(
            left = cx - dp(68),
            top = cy - dp(32),
            right = cx + dp(68),
            bottom = cy + dp(32)
        )
        updateBubbleState(FloatingBubbleState.Working("WhatsApp খুলছি..."))
        showHighlight(demoBounds, "এটা এখানে — দেখিয়ে দিলাম!")
    }

    suspend fun hideTemporarilyForScreenshot() {
        suspendCancellableCoroutine<Unit> { cont ->
            mainHandler.post {
                bubbleView?.visibility = View.INVISIBLE
                pointerView?.visibility = View.INVISIBLE
                // Wait one short frame so SurfaceFlinger drops the overlay before capture.
                mainHandler.postDelayed({
                    if (cont.isActive) cont.resume(Unit)
                }, 48L)
            }
        }
    }

    fun restoreAfterScreenshot() {
        runOnMain {
            if (_bubbleState.value != FloatingBubbleState.Hidden) {
                bubbleView?.visibility = View.VISIBLE
            }
            if (_pointerState.value.visible) {
                pointerView?.visibility = View.VISIBLE
            }
        }
    }

    private fun moveBubbleBy(dx: Int, dy: Int) {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val dm = service.resources.displayMetrics
        params.x = (params.x + dx).coerceIn(0, (dm.widthPixels - view.width).coerceAtLeast(0))
        params.y = (params.y + dy).coerceIn(dp(24), (dm.heightPixels - view.height).coerceAtLeast(dp(24)))
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun clampBubbleInsideScreen() {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        view.post {
            val dm = service.resources.displayMetrics
            params.x = params.x.coerceIn(0, (dm.widthPixels - view.width).coerceAtLeast(0))
            params.y = params.y.coerceIn(dp(24), (dm.heightPixels - view.height).coerceAtLeast(dp(24)))
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            service.resources.displayMetrics
        ).toInt()
}
