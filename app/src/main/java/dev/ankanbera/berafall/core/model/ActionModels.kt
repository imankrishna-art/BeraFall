package dev.ankanbera.berafall.core.model

import kotlinx.serialization.Serializable

data class ScreenBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
}

data class ScreenElement(
    val index: Int,
    val className: String,
    val text: String,
    val contentDescription: String,
    val viewId: String?,
    val clickable: Boolean,
    val editable: Boolean,
    val isPassword: Boolean,
    val bounds: ScreenBounds
)

data class ScreenSnapshot(
    val packageName: String,
    val elements: List<ScreenElement>,
    val screenshotJpeg: ByteArray? = null,
    val captureTimeMs: Long = System.currentTimeMillis()
)

@Serializable
sealed interface AgentAction {
    @Serializable data class OpenApp(val packageName: String, val label: String) : AgentAction
    @Serializable data class Tap(val elementIndex: Int? = null, val x: Int? = null, val y: Int? = null) : AgentAction
    @Serializable data class TypeText(val elementIndex: Int?, val text: String, val submit: Boolean = false) : AgentAction
    @Serializable data class Scroll(val direction: String) : AgentAction
    @Serializable data class Highlight(val elementIndex: Int, val label: String) : AgentAction
    @Serializable data class Confirm(val summary: String, val kind: String) : AgentAction
    @Serializable data class Handover(val reason: String) : AgentAction
    @Serializable data class Done(val message: String) : AgentAction
}

enum class HandoverReason {
    PASSWORD_FIELD,
    BLOCKED_FINANCIAL_APP,
    CAPTCHA_DETECTED,
    OTP_OR_PIN_DETECTED,
    MODEL_NOT_READY,
    SECURE_SCREEN
}

data class ConfirmRequest(
    val summary: String,
    val kind: String,
    val pendingAction: AgentAction
)
