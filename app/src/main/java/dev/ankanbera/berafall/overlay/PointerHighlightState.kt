package dev.ankanbera.berafall.overlay

import dev.ankanbera.berafall.core.model.ScreenBounds

/**
 * State for the glowing Sky Blue pointer and circular "দেখিয়ে দাও" highlight ring.
 * Rendered with FLAG_NOT_TOUCHABLE so touches pass straight through to the app underneath.
 */
data class PointerHighlightState(
    val visible: Boolean = false,
    val pointerX: Float = 0f,
    val pointerY: Float = 0f,
    val highlightBounds: ScreenBounds? = null,
    val highlightLabel: String? = null
)
