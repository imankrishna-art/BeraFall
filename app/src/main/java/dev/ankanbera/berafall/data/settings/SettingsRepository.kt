package dev.ankanbera.berafall.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.ankanbera.berafall.core.config.AppConstants
import dev.ankanbera.berafall.core.model.AssistantMode
import dev.ankanbera.berafall.core.model.SttEngineChoice
import dev.ankanbera.berafall.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.berafallDataStore by preferencesDataStore(name = "berafall_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val MODE = stringPreferencesKey("selected_mode")
        val STT_ENGINE = stringPreferencesKey("stt_engine")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_WORD = stringPreferencesKey("wake_word")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver_mode")
        val CUSTOM_BLOCKED = stringSetPreferencesKey("custom_blocked_packages")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<UserSettings> = context.berafallDataStore.data.map { prefs ->
        UserSettings(
            languageTag = prefs[Keys.LANGUAGE_TAG] ?: AppConstants.DEFAULT_LANGUAGE_TAG,
            selectedMode = runCatching {
                AssistantMode.valueOf(prefs[Keys.MODE] ?: AssistantMode.LITE.name)
            }.getOrDefault(AssistantMode.LITE),
            sttEngine = runCatching {
                SttEngineChoice.valueOf(
                    prefs[Keys.STT_ENGINE] ?: SttEngineChoice.ANDROID_SPEECH_RECOGNIZER.name
                )
            }.getOrDefault(SttEngineChoice.ANDROID_SPEECH_RECOGNIZER),
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakeWord = prefs[Keys.WAKE_WORD] ?: AppConstants.DEFAULT_WAKE_WORD,
            batterySaverMode = prefs[Keys.BATTERY_SAVER] ?: true,
            customBlockedPackages = prefs[Keys.CUSTOM_BLOCKED] ?: emptySet(),
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false
        )
    }

    suspend fun setLanguage(tag: String) {
        context.berafallDataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }

    suspend fun setMode(mode: AssistantMode) {
        context.berafallDataStore.edit { it[Keys.MODE] = mode.name }
    }

    suspend fun setSttEngine(choice: SttEngineChoice) {
        context.berafallDataStore.edit { it[Keys.STT_ENGINE] = choice.name }
    }

    suspend fun setWakeWord(enabled: Boolean, phrase: String) {
        context.berafallDataStore.edit {
            it[Keys.WAKE_WORD_ENABLED] = enabled
            it[Keys.WAKE_WORD] = phrase.trim().ifEmpty { AppConstants.DEFAULT_WAKE_WORD }
        }
    }

    suspend fun setBatterySaver(enabled: Boolean) {
        context.berafallDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun setCustomBlockedPackages(packages: Set<String>) {
        context.berafallDataStore.edit { it[Keys.CUSTOM_BLOCKED] = packages }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.berafallDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }
}
