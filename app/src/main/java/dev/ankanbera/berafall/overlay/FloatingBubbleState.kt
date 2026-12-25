package dev.ankanbera.berafall.overlay

import dev.ankanbera.berafall.core.model.ConfirmRequest

sealed interface FloatingBubbleState {
    data object Hidden : FloatingBubbleState
    data object Idle : FloatingBubbleState
    data object Listening : FloatingBubbleState
    data class Working(val statusText: String) : FloatingBubbleState
    data class WaitingConfirm(val request: ConfirmRequest) : FloatingBubbleState
    data class Handover(val message: String) : FloatingBubbleState
}
