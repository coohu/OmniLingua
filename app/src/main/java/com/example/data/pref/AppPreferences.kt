package com.example.data.pref

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("omnilingua_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_GOOGLE_KEY = "google_api_key"
        private const val KEY_OPENAI_KEY = "openai_api_key"
        private const val KEY_OPENAI_URL = "openai_base_url"
        private const val KEY_ANTHROPIC_KEY = "anthropic_api_key"
        private const val KEY_ANTHROPIC_URL = "anthropic_base_url"
        private const val KEY_OLLAMA_URL = "ollama_base_url"
        
        private const val KEY_CURRENT_PROVIDER = "current_provider"
        private const val KEY_CURRENT_MODEL = "current_model"
        private const val KEY_FALLBACK_PROVIDER = "fallback_provider"
        private const val KEY_FALLBACK_MODEL = "fallback_model"
        
        private const val KEY_TTS_SPEED = "tts_speed"
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_SHOW_TRANSLATION = "show_translation_default"
        private const val KEY_UI_LANGUAGE = "ui_language"
        
        private const val DEFAULT_OPENAI_URL = "https://api.openai.com/v1"
        private const val DEFAULT_ANTHROPIC_URL = "https://api.anthropic.com"
        private const val DEFAULT_OLLAMA_URL = "http://10.0.2.2:11434/v1" // standard android emulator localhost loopback
    }

    var googleApiKey: String
        get() = prefs.getString(KEY_GOOGLE_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GOOGLE_KEY, value).apply()

    var openaiApiKey: String
        get() = prefs.getString(KEY_OPENAI_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_OPENAI_KEY, value).apply()

    var openaiBaseUrl: String
        get() = prefs.getString(KEY_OPENAI_URL, DEFAULT_OPENAI_URL) ?: DEFAULT_OPENAI_URL
        set(value) = prefs.edit().putString(KEY_OPENAI_URL, value).apply()

    var anthropicApiKey: String
        get() = prefs.getString(KEY_ANTHROPIC_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ANTHROPIC_KEY, value).apply()

    var anthropicBaseUrl: String
        get() = prefs.getString(KEY_ANTHROPIC_URL, DEFAULT_ANTHROPIC_URL) ?: DEFAULT_ANTHROPIC_URL
        set(value) = prefs.edit().putString(KEY_ANTHROPIC_URL, value).apply()

    var ollamaBaseUrl: String
        get() = prefs.getString(KEY_OLLAMA_URL, DEFAULT_OLLAMA_URL) ?: DEFAULT_OLLAMA_URL
        set(value) = prefs.edit().putString(KEY_OLLAMA_URL, value).apply()

    var currentProvider: String
        get() = prefs.getString(KEY_CURRENT_PROVIDER, "google") ?: "google"
        set(value) = prefs.edit().putString(KEY_CURRENT_PROVIDER, value).apply()

    var currentModel: String
        get() = prefs.getString(KEY_CURRENT_MODEL, "gemini-3.5-flash") ?: "gemini-3.5-flash"
        set(value) = prefs.edit().putString(KEY_CURRENT_MODEL, value).apply()

    var fallbackProvider: String
        get() = prefs.getString(KEY_FALLBACK_PROVIDER, "none") ?: "none"
        set(value) = prefs.edit().putString(KEY_FALLBACK_PROVIDER, value).apply()

    var fallbackModel: String
        get() = prefs.getString(KEY_FALLBACK_MODEL, "gemini-3.5-flash") ?: "gemini-3.5-flash"
        set(value) = prefs.edit().putString(KEY_FALLBACK_MODEL, value).apply()

    var ttsSpeed: Float
        get() = prefs.getFloat(KEY_TTS_SPEED, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_TTS_SPEED, value).apply()

    var ttsPitch: Float
        get() = prefs.getFloat(KEY_TTS_PITCH, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_TTS_PITCH, value).apply()

    var showTranslationByDefault: Boolean
        get() = prefs.getBoolean(KEY_SHOW_TRANSLATION, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_TRANSLATION, value).apply()

    var uiLanguage: String
        get() = prefs.getString(KEY_UI_LANGUAGE, "en") ?: "en"
        set(value) = prefs.edit().putString(KEY_UI_LANGUAGE, value).apply()

    // Resolves keys, using BuildConfig as fallback for Google
    fun getEffectiveGoogleApiKey(): String {
        val key = googleApiKey
        return if (key.isNotEmpty()) key else BuildConfig.GEMINI_API_KEY
    }
}
