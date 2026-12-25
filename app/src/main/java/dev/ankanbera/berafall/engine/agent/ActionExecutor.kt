package dev.ankanbera.berafall.engine.agent

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import dev.ankanbera.berafall.core.config.AppConstants
import dev.ankanbera.berafall.core.model.AgentAction
import dev.ankanbera.berafall.core.model.ScreenBounds
import dev.ankanbera.berafall.core.model.ScreenElement
import dev.ankanbera.berafall.core.model.ScreenSnapshot
import dev.ankanbera.berafall.core.safety.SafetyGuard
import dev.ankanbera.berafall.overlay.OverlayController
import dev.ankanbera.berafall.overlay.PointerHighlightState
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Contract for executing validated agent actions on the active screen.
 */
interface ActionExecutor {
    suspend fun execute(action: AgentAction, snapshot: ScreenSnapshot): Result<String>
    fun cancelActiveGesture()
}

/**
 * Executes validated actions via AccessibilityService:
 * open_app, tap, type_text (password-blocked), scroll, highlight ("দেখিয়ে দাও").
 */
class AccessibilityActionExecutor(
    private val service: AccessibilityService,
    private val overlayController: OverlayController
) : ActionExecutor {

    @Volatile
    private var cancelled = false

    override suspend fun execute(action: AgentAction, snapshot: ScreenSnapshot): Result<String> {
        cancelled = false
        return when (action) {
            is AgentAction.OpenApp -> openApp(action.packageName, action.label)
            is AgentAction.Tap -> performTap(action, snapshot)
            is AgentAction.TypeText -> performType(action, snapshot)
            is AgentAction.Scroll -> performScroll(action.direction)
            is AgentAction.Highlight -> performHighlight(action, snapshot)
            is AgentAction.Confirm -> Result.success(action.summary)
            is AgentAction.Handover -> Result.success(AppConstants.USER_HANDOVER_MESSAGE)
            is AgentAction.Done -> Result.success(action.message)
        }
    }

    override fun cancelActiveGesture() {
        cancelled = true
        overlayController.clearPointerAndHighlight()
    }

    private fun openApp(packageName: String, label: String): Result<String> {
        if (packageName in SafetyGuard.defaultBlockedPackages) {
            return Result.failure(IllegalStateException(AppConstants.USER_HANDOVER_MESSAGE))
        }
        val intent = service.packageManager.getLaunchIntentForPackage(packageName)
            ?: return Result.failure(IllegalStateException("$label খুঁজে পাওয়া যায়নি ($packageName)"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        service.startActivity(intent)
        return Result.success("$label খুলছি...")
    }

    private suspend fun performTap(action: AgentAction.Tap, snapshot: ScreenSnapshot): Result<String> {
        if (cancelled) return Result.failure(IllegalStateException("Cancelled"))
        val element = action.elementIndex?.let { idx -> snapshot.elements.firstOrNull { it.index == idx } }
        if (element != null && SafetyGuard.isElementBlocked(element)) {
            return Result.failure(IllegalStateException(AppConstants.USER_HANDOVER_MESSAGE))
        }
        val tx = (element?.bounds?.centerX ?: action.x)
            ?: return Result.failure(IllegalStateException("Missing tap coordinates"))
        val ty = (element?.bounds?.centerY ?: action.y)
            ?: return Result.failure(IllegalStateException("Missing tap coordinates"))

        overlayController.updatePointer(
            PointerHighlightState(
                visible = true,
                pointerX = tx.toFloat(),
                pointerY = ty.toFloat(),
                highlightBounds = element?.bounds
            )
        )

        val ok = dispatchStroke(tx.toFloat(), ty.toFloat(), tx.toFloat(), ty.toFloat(), durationMs = 70L)
        return if (ok) Result.success("ট্যাপ সম্পন্ন") else Result.failure(IllegalStateException("Tap gesture failed"))
    }

    private suspend fun performType(action: AgentAction.TypeText, snapshot: ScreenSnapshot): Result<String> {
        if (cancelled) return Result.failure(IllegalStateException("Cancelled"))
        val element = action.elementIndex?.let { idx -> snapshot.elements.firstOrNull { it.index == idx } }
        if (element != null && SafetyGuard.isElementBlocked(element)) {
            return Result.failure(IllegalStateException(AppConstants.USER_HANDOVER_MESSAGE))
        }

        val root = service.rootInActiveWindow
            ?: return Result.failure(IllegalStateException("Active window unavailable"))
        val node = findMatchingNode(root, element)
            ?: return Result.failure(IllegalStateException("Editable field পাওয়া যায়নি"))
        if (node.isPassword) {
            return Result.failure(IllegalStateException(AppConstants.USER_HANDOVER_MESSAGE))
        }

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, action.text)
        }
        val setOk = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (setOk && action.submit) {
            node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        }
        return if (setOk) Result.success("লিখে দিয়েছি") else Result.failure(IllegalStateException("Text input failed"))
    }

    private suspend fun performScroll(direction: String): Result<String> {
        if (cancelled) return Result.failure(IllegalStateException("Cancelled"))
        val dm = service.resources.displayMetrics
        val cx = dm.widthPixels / 2f
        val (sx, sy, ex, ey) = when (direction.lowercase()) {
            "down" -> listOf(cx, dm.heightPixels * 0.72f, cx, dm.heightPixels * 0.28f)
            "up" -> listOf(cx, dm.heightPixels * 0.28f, cx, dm.heightPixels * 0.72f)
            "left" -> listOf(dm.widthPixels * 0.80f, dm.heightPixels * 0.50f, dm.widthPixels * 0.20f, dm.heightPixels * 0.50f)
            "right" -> listOf(dm.widthPixels * 0.20f, dm.heightPixels * 0.50f, dm.widthPixels * 0.80f, dm.heightPixels * 0.50f)
            else -> return Result.failure(IllegalArgumentException("Unknown scroll direction: $direction"))
        }
        val ok = dispatchStroke(sx, sy, ex, ey, durationMs = 260L)
        return if (ok) Result.success("স্ক্রল করছি...") else Result.failure(IllegalStateException("Scroll gesture failed"))
    }

    private fun performHighlight(action: AgentAction.Highlight, snapshot: ScreenSnapshot): Result<String> {
        val element = snapshot.elements.firstOrNull { it.index == action.elementIndex }
            ?: return Result.failure(IllegalStateException("Element #${action.elementIndex} পাওয়া যায়নি"))
        val label = action.label.ifBlank { "এখানে দেখো!" }
        overlayController.showHighlight(element.bounds, label)
        return Result.success("দেখিয়ে দিলাম: $label")
    }

    private suspend fun dispatchStroke(
        sx: Float,
        sy: Float,
        ex: Float,
        ey: Float,
        durationMs: Long
    ): Boolean = suspendCancellableCoroutine { cont ->
        val path = Path().apply {
            moveTo(sx, sy)
            if (sx != ex || sy != ey) lineTo(ex, ey)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val dispatched = service.dispatchGesture(
            gesture,
            object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(false)
                }
            },
            null
        )
        if (!dispatched && cont.isActive) cont.resume(false)
    }

    private fun findMatchingNode(
        root: AccessibilityNodeInfo,
        target: ScreenElement?
    ): AccessibilityNodeInfo? {
        val rect = android.graphics.Rect()
        fun walk(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            if (target == null && node.isFocused && node.isEditable) return node
            if (target != null) {
                node.getBoundsInScreen(rect)
                val b = ScreenBounds(rect.left, rect.top, rect.right, rect.bottom)
                if (b == target.bounds && node.isEditable) return node
            }
            for (i in 0 until node.childCount) {
                walk(node.getChild(i))?.let { return it }
            }
            return null
        }
        return walk(root)
    }
}
