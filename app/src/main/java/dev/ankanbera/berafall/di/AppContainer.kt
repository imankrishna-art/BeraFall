package dev.ankanbera.berafall.di

import android.content.Context
import dev.ankanbera.berafall.core.model.SttEngineChoice
import dev.ankanbera.berafall.data.models.ModelStorageManager
import dev.ankanbera.berafall.data.models.OkHttpResumableDownloader
import dev.ankanbera.berafall.data.models.ResumableDownloader
import dev.ankanbera.berafall.data.settings.SettingsRepository
import dev.ankanbera.berafall.engine.llm.LlamaCppLocalLlmEngine
import dev.ankanbera.berafall.engine.llm.LocalLlmEngine
import dev.ankanbera.berafall.engine.voice.AndroidSpeechSttEngine
import dev.ankanbera.berafall.engine.voice.OfflineWhisperSttEngine
import dev.ankanbera.berafall.engine.voice.SttEngine
import java.io.File

/**
 * Lightweight manual DI container (zero extra framework bloat).
 * Developer: ANKAN BERA | Organization: ANKAN CORPORATION
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val modelStorageManager: ModelStorageManager = ModelStorageManager(appContext)
    val resumableDownloader: ResumableDownloader = OkHttpResumableDownloader(modelStorageManager)
    val llmEngine: LocalLlmEngine = LlamaCppLocalLlmEngine()

    val offlineSttDir: File
        get() = File(appContext.getExternalFilesDir("stt") ?: appContext.filesDir, "offline-pack").apply {
            if (!exists()) mkdirs()
        }

    fun createSttEngine(choice: SttEngineChoice): SttEngine = when (choice) {
        SttEngineChoice.ANDROID_SPEECH_RECOGNIZER -> AndroidSpeechSttEngine(appContext)
        SttEngineChoice.OFFLINE_WHISPER_OR_SHERPA -> OfflineWhisperSttEngine(offlineSttDir.absolutePath)
    }
}
