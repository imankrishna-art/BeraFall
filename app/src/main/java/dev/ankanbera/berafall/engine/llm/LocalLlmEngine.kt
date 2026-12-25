package dev.ankanbera.berafall.engine.llm

import dev.ankanbera.berafall.core.model.AssistantMode

interface LocalLlmEngine {
    val isLoaded: Boolean
    val loadedMode: AssistantMode?

    suspend fun load(
        mode: AssistantMode,
        modelPath: String,
        mmprojPath: String?,
        contextSize: Int = 4096,
        threads: Int = 4
    ): Result<Unit>

    suspend fun generateActionJson(
        prompt: String,
        screenshotJpeg: ByteArray? = null,
        gbnfGrammar: String? = null
    ): Result<String>

    fun cancel()
    fun unload()
}
