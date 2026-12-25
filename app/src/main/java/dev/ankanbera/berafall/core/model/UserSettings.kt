package dev.ankanbera.berafall.core.model

import dev.ankanbera.berafall.core.config.AppConstants

enum class SttEngineChoice(val displayName: String, val sizeHint: String) {
    /** Option A (Default): Built-in SpeechRecognizer (bn-BD / bn-IN), 0 MB extra. */
    ANDROID_SPEECH_RECOGNIZER(
        displayName = "Android Built-in SpeechRecognizer",
        sizeHint = "0 MB • Offline pack থাকলে Offline"
    ),

    /** Option B (Optional): Downloadable 100% offline sherpa-onnx / whisper.cpp pack. */
    OFFLINE_WHISPER_OR_SHERPA(
        displayName = "sherpa-onnx / whisper.cpp Offline",
        sizeHint = "240–480 MB • 100% Offline"
    )
}

data class UserSettings(
    val languageTag: String = AppConstants.DEFAULT_LANGUAGE_TAG,
    val selectedMode: AssistantMode = AssistantMode.LITE,
    val sttEngine: SttEngineChoice = SttEngineChoice.ANDROID_SPEECH_RECOGNIZER,
    val wakeWordEnabled: Boolean = false,
    val wakeWord: String = AppConstants.DEFAULT_WAKE_WORD,
    val batterySaverMode: Boolean = true,
    val customBlockedPackages: Set<String> = emptySet(),
    val onboardingCompleted: Boolean = false
)
