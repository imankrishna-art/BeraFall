package dev.ankanbera.berafall.engine.llm

import dev.ankanbera.berafall.core.model.AssistantMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Thread-safe LocalLlmEngine backed by LlamaCppBridge (libllama.so + libmtmd.so).
 */
class LlamaCppLocalLlmEngine : LocalLlmEngine {

    private val mutex = Mutex()

    @Volatile
    private var nativeHandle: Long = 0L

    @Volatile
    private var currentMode: AssistantMode? = null

    override val isLoaded: Boolean
        get() = nativeHandle != 0L

    override val loadedMode: AssistantMode?
        get() = currentMode

    override suspend fun load(
        mode: AssistantMode,
        modelPath: String,
        mmprojPath: String?,
        contextSize: Int,
        threads: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                if (!LlamaCppBridge.nativeIsAvailable()) {
                    error("libllama.so এখনো লিঙ্ক করা হয়নি। scripts/setup_llama_cpp.sh চালিয়ে BERAFALL_ENABLE_LLAMA=ON দিয়ে বিল্ড করুন।")
                }
                if (mode.requiresMmproj && mmprojPath.isNullOrBlank()) {
                    error("${mode.title}-এর জন্য mmproj ফাইল আবশ্যক।")
                }
                unloadInternal()
                val handle = LlamaCppBridge.nativeLoadModel(
                    modelPath = modelPath,
                    mmprojPath = mmprojPath,
                    contextSize = contextSize,
                    threads = threads.coerceIn(1, 8)
                )
                if (handle == 0L) error("মডেল লোড করা যায়নি ($modelPath)")
                nativeHandle = handle
                currentMode = mode
            }
        }
    }

    override suspend fun generateActionJson(
        prompt: String,
        screenshotJpeg: ByteArray?,
        gbnfGrammar: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val handle = nativeHandle
                if (handle == 0L) error("কোনো Local LLM লোড করা নেই।")
                LlamaCppBridge.nativeGenerate(
                    handle = handle,
                    prompt = prompt,
                    jpegBytesOrNull = screenshotJpeg,
                    gbnfGrammarOrNull = gbnfGrammar
                )
            }
        }
    }

    override fun cancel() {
        val handle = nativeHandle
        if (handle != 0L) {
            runCatching { LlamaCppBridge.nativeCancel(handle) }
        }
    }

    override fun unload() {
        unloadInternal()
    }

    private fun unloadInternal() {
        val handle = nativeHandle
        nativeHandle = 0L
        currentMode = null
        if (handle != 0L) {
            runCatching { LlamaCppBridge.nativeUnload(handle) }
        }
    }
}
