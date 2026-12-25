package com.example.settings

import android.content.Context
import android.content.SharedPreferences
import com.example.security.KeystoreCrypto
import com.example.security.StringCipher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SpeechLanguageMode(val displayLabel: String, val localeTag: String?) {
    AUTO("Auto (EN / Hinglish / HI)", null),
    ENGLISH("English", "en-IN"),
    HINDI("Hindi / Hinglish", "hi-IN")
}

data class AppSettings(
    val hasApiKey: Boolean = false,
    val selectedModel: String = SettingsRepository.DEFAULT_MODEL,
    val ttsEnabled: Boolean = true,
    val languageMode: SpeechLanguageMode = SpeechLanguageMode.AUTO,
    val screenReadingAcknowledged: Boolean = false
)

class SettingsRepository(
    context: Context,
    private val cipher: StringCipher = KeystoreCrypto("isha_ai_settings_key_v1")
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun getApiKey(): String {
        val encrypted = prefs.getString(KEY_API_KEY_ENC, "").orEmpty()
        if (encrypted.isEmpty()) return ""
        return cipher.decrypt(encrypted).trim()
    }

    fun setApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        val editor = prefs.edit()
        if (trimmed.isEmpty()) {
            editor.remove(KEY_API_KEY_ENC)
        } else {
            editor.putString(KEY_API_KEY_ENC, cipher.encrypt(trimmed))
        }
        editor.apply()
        _settings.value = loadSettings()
    }

    fun clearApiKey() {
        prefs.edit().remove(KEY_API_KEY_ENC).apply()
        _settings.value = loadSettings()
    }

    fun setModel(model: String) {
        val sanitized = model.trim().ifEmpty { DEFAULT_MODEL }
        prefs.edit().putString(KEY_MODEL, sanitized).apply()
        _settings.value = loadSettings()
    }

    fun setTtsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TTS_ENABLED, enabled).apply()
        _settings.value = loadSettings()
    }

    fun setLanguageMode(mode: SpeechLanguageMode) {
        prefs.edit().putString(KEY_LANGUAGE_MODE, mode.name).apply()
        _settings.value = loadSettings()
    }

    fun setScreenReadingAcknowledged(acknowledged: Boolean) {
        prefs.edit().putBoolean(KEY_SCREEN_ACK, acknowledged).apply()
        _settings.value = loadSettings()
    }

    private fun loadSettings(): AppSettings {
        val encKey = prefs.getString(KEY_API_KEY_ENC, "").orEmpty()
        val hasKey = encKey.isNotEmpty() && cipher.decrypt(encKey).isNotBlank()
        val model = prefs.getString(KEY_MODEL, DEFAULT_MODEL)?.ifBlank { DEFAULT_MODEL } ?: DEFAULT_MODEL
        val tts = prefs.getBoolean(KEY_TTS_ENABLED, true)
        val langName = prefs.getString(KEY_LANGUAGE_MODE, SpeechLanguageMode.AUTO.name)
        val langMode = SpeechLanguageMode.entries.firstOrNull { it.name == langName }
            ?: SpeechLanguageMode.AUTO
        val ack = prefs.getBoolean(KEY_SCREEN_ACK, false)
        return AppSettings(
            hasApiKey = hasKey,
            selectedModel = model,
            ttsEnabled = tts,
            languageMode = langMode,
            screenReadingAcknowledged = ack
        )
    }

    companion object {
        private const val PREFS_NAME = "isha_secure_prefs"
        private const val KEY_API_KEY_ENC = "gemini_api_key_enc"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_TTS_ENABLED = "tts_enabled"
        private const val KEY_LANGUAGE_MODE = "language_mode"
        private const val KEY_SCREEN_ACK = "screen_ack"

        const val DEFAULT_MODEL = "gemini-3.8-live"
        val PRESET_MODELS = listOf(
            "gemini-3.8-live",
            "gemini-3.8-flash",
            "gemini-4-hydrogen",
            "gemini-3.5-flash-lite"
        )
    }
}
