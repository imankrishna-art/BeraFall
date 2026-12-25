package dev.ankanbera.berafall.engine.llm

/**
 * JNI wrapper over native libberafall_llama.so (links libllama.so + libmtmd.so when enabled).
 */
object LlamaCppBridge {
    init {
        System.loadLibrary("berafall_llama")
    }

    external fun nativeIsAvailable(): Boolean
    external fun nativeLoadModel(
        modelPath: String,
        mmprojPath: String?,
        contextSize: Int,
        threads: Int
    ): Long

    external fun nativeGenerate(
        handle: Long,
        prompt: String,
        jpegBytesOrNull: ByteArray?,
        gbnfGrammarOrNull: String?
    ): String

    external fun nativeCancel(handle: Long)
    external fun nativeUnload(handle: Long)
}
