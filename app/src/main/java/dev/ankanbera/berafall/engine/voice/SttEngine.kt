package dev.ankanbera.berafall.engine.voice

import kotlinx.coroutines.flow.Flow

sealed interface SttEvent {
    data object Ready : SttEvent
    data class Partial(val text: String) : SttEvent
    data class Final(val text: String) : SttEvent
    data class Error(val message: String) : SttEvent
}

interface SttEngine {
    val isOfflineGuaranteed: Boolean
    fun listen(languageTag: String): Flow<SttEvent>
    fun stop()
}
