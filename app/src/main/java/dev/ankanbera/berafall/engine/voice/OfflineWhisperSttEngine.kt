package dev.ankanbera.berafall.engine.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.io.File

/**
 * Option B (Optional, ~240–480 MB): 100% offline sherpa-onnx / whisper.cpp STT pack.
 * Checks for installed model files locally; does not send audio to any server.
 */
class OfflineWhisperSttEngine(
    private val modelDirPath: String
) : SttEngine {

    override val isOfflineGuaranteed: Boolean = true

    fun isPackInstalled(): Boolean {
        val dir = File(modelDirPath)
        if (!dir.isDirectory) return false
        val files = dir.listFiles().orEmpty()
        return files.any { it.extension in setOf("onnx", "bin") && it.length() > 10_000_000L }
    }

    override fun listen(languageTag: String): Flow<SttEvent> {
        if (!isPackInstalled()) {
            return flowOf(
                SttEvent.Error(
                    "Offline sherpa-onnx / whisper.cpp প্যাক ইনস্টল নেই। Settings থেকে প্যাক ডাউনলোড করুন অথবা Option A ব্যবহার করুন।"
                )
            )
        }
        return flowOf(
            SttEvent.Error(
                "প্যাক পাওয়া গেছে ($modelDirPath)। পরের ধাপে native sherpa-onnx/whisper.cpp AAR যুক্ত করলেই চালু হবে।"
            )
        )
    }

    override fun stop() = Unit
}
