package com.example.data.pref

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.BuildConfig
import androidx.core.content.edit
import coil.util.DebugLogger

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("omnilingua_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_GOOGLE_KEY = "google_api_key"
        private const val KEY_GOOGLE_URL = "google_base_url"
        private const val KEY_GOOGLE_MODEL = "google_model"
        private const val KEY_GOOGLE_FALLBACK_MODEL = "google_fallback_model"
        private const val KEY_OPENAI_KEY = "openai_api_key"
        private const val KEY_OPENAI_URL = "openai_base_url"
        private const val KEY_OPENAI_MODEL = "openai_model"
        private const val KEY_OPENAI_FALLBACK_MODEL = "openai_fallback_model"
        private const val KEY_CURRENT_PROVIDER = "current_provider"
        private const val KEY_TTS_SPEED = "tts_speed"
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_SHOW_TRANSLATION = "show_translation_default"
        private const val KEY_UI_LANGUAGE = "ui_language"
        private const val DEFAULT_GOOGLE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val DEFAULT_OPENAI_URL = "https://openrouter.ai/api/v1"
        private const val CHARACTER_NAME = "character_name"
        private const val CHARACTER_DESC = "character_desc"
        private const val KEY_LLM_NODES_JSON = "llm_nodes_json_v2"
        private const val KEY_ASR_SWITCH = "asr_switch"
        private const val KEY_TTS_SWITCH = "tts_switch"
    }
    var characterName: String
        get() = prefs.getString(CHARACTER_NAME, "Alice")?: "Alice"
        set(value) = prefs.edit { putString(CHARACTER_NAME,value) }
    var characterDesc: String
        get() = prefs.getString(CHARACTER_DESC,"")?: ""
        set(value) = prefs.edit { putString(CHARACTER_DESC,value)}
    var googleApiKey: String
        get() = prefs.getString(KEY_GOOGLE_KEY, "") ?: ""
        set(value) = prefs.edit { putString(KEY_GOOGLE_KEY, value) }
    var googleBaseUrl: String
        get() = prefs.getString(KEY_GOOGLE_URL, DEFAULT_GOOGLE_URL) ?: DEFAULT_GOOGLE_URL
        set(value) = prefs.edit { putString(KEY_GOOGLE_URL, value) }

    var googleModel: String
        get() = prefs.getString(KEY_GOOGLE_MODEL, "gemini-3.5-flash") ?: "gemini-3.5-flash"
        set(value) = prefs.edit { putString(KEY_GOOGLE_MODEL, value) }

    var googleFallbackModel: String
        get() = prefs.getString(KEY_GOOGLE_FALLBACK_MODEL, "gemini-3.5-flash") ?: "gemini-3.5-flash"
        set(value) = prefs.edit { putString(KEY_GOOGLE_FALLBACK_MODEL, value) }

    var openaiApiKey: String
        get() = prefs.getString(KEY_OPENAI_KEY, "") ?: ""
        set(value) = prefs.edit { putString(KEY_OPENAI_KEY, value) }

    var openaiBaseUrl: String
        get() = prefs.getString(KEY_OPENAI_URL, DEFAULT_OPENAI_URL) ?: DEFAULT_OPENAI_URL
        set(value) = prefs.edit { putString(KEY_OPENAI_URL, value) }

    var openaiModel: String
        get() = prefs.getString(KEY_OPENAI_MODEL, "openai/gpt-oss-20b:free") ?: "openai/gpt-oss-20b:free"
        set(value) = prefs.edit { putString(KEY_OPENAI_MODEL, value) }

    var openaiFallbackModel: String
        get() = prefs.getString(KEY_OPENAI_FALLBACK_MODEL, "openai/gpt-5.6-sol") ?: "openai/gpt-5.6-sol"
        set(value) = prefs.edit { putString(KEY_OPENAI_FALLBACK_MODEL, value) }

    var currentProvider: String
        get() = prefs.getString(KEY_CURRENT_PROVIDER, "google") ?: "google"
        set(value) = prefs.edit { putString(KEY_CURRENT_PROVIDER, value) }

    var ttsSpeed: Float
        get() = prefs.getFloat(KEY_TTS_SPEED, 1.0f)
        set(value) = prefs.edit { putFloat(KEY_TTS_SPEED, value) }

    var ttsPitch: Float
        get() = prefs.getFloat(KEY_TTS_PITCH, 1.0f)
        set(value) = prefs.edit { putFloat(KEY_TTS_PITCH, value) }

    var showTranslationByDefault: Boolean
        get() = prefs.getBoolean(KEY_SHOW_TRANSLATION, false)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_TRANSLATION, value) }

    var uiLanguage: String
        get() = prefs.getString(KEY_UI_LANGUAGE, "en") ?: "en"
        set(value) = prefs.edit { putString(KEY_UI_LANGUAGE, value) }
    var asrSwitch: Boolean
        get() = prefs.getBoolean(KEY_ASR_SWITCH, false)
        set(value) = prefs.edit { putBoolean(KEY_ASR_SWITCH, value) }
    var ttsSwitch: Boolean
        get() = prefs.getBoolean(KEY_TTS_SWITCH, false)
        set(value) = prefs.edit { putBoolean(KEY_TTS_SWITCH, value) }
    fun getEffectiveGoogleApiKey(): String {
        val key = googleApiKey
        return if (key.isNotEmpty()) key else BuildConfig.GEMINI_API_KEY
    }
    fun getLlmNodes(): List<LlmNodeConfig> {
        val jsonStr = prefs.getString(KEY_LLM_NODES_JSON, null)
        if (!jsonStr.isNullOrEmpty()) {
            try {
                val jsonArray = org.json.JSONArray(jsonStr)
                val list = mutableListOf<LlmNodeConfig>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val provider = obj.optString("provider", "openai")
                    list.add(
                        LlmNodeConfig(
                            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                            provider = provider,
                            baseUrl = obj.optString("baseUrl", LlmNodeConfig.getDefaultBaseUrl(provider)),
                            apiKey = obj.optString("apiKey", ""),
                            textModelId = obj.optString("textModelId", LlmNodeConfig.getDefaultTextModelId(provider)),
                            audioModelId = obj.optString("audioModelId", LlmNodeConfig.getDefaultAudioModelId(provider))
                        )
                    )
                }
                if (list.isNotEmpty()) return list
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Return default set if no saved JSON config exists
        val defaultList = listOf(
            LlmNodeConfig(
                id = "node_google_default",
                provider = "google",
                baseUrl = googleBaseUrl.ifEmpty { LlmNodeConfig.getDefaultBaseUrl("google") },
                apiKey = googleApiKey,
                textModelId = googleModel.ifEmpty { LlmNodeConfig.getDefaultTextModelId("google") },
                audioModelId = googleFallbackModel.ifEmpty { LlmNodeConfig.getDefaultAudioModelId("google") }
            ),
            LlmNodeConfig(
                id = "node_openai_default",
                provider = "openai",
                baseUrl = openaiBaseUrl.ifEmpty { LlmNodeConfig.getDefaultBaseUrl("openai") },
                apiKey = openaiApiKey,
                textModelId = openaiModel.ifEmpty { LlmNodeConfig.getDefaultTextModelId("openai") },
                audioModelId = openaiFallbackModel.ifEmpty { LlmNodeConfig.getDefaultAudioModelId("openai") }
            )
        )
        saveLlmNodes(defaultList)
        return defaultList
    }

    fun saveLlmNodes(nodes: List<LlmNodeConfig>) {
        val jsonArray = org.json.JSONArray()
        for (node in nodes) {
            val obj = org.json.JSONObject()
            obj.put("id", node.id)
            obj.put("provider", node.provider)
            obj.put("baseUrl", node.baseUrl)
            obj.put("apiKey", node.apiKey)
            obj.put("textModelId", node.textModelId)
            obj.put("audioModelId", node.audioModelId)
            jsonArray.put(obj)
        }
        prefs.edit { putString(KEY_LLM_NODES_JSON, jsonArray.toString()) }
        Log.d("LlmConfig", jsonArray.toString())
    }
}

data class LlmNodeConfig(
    val id: String = java.util.UUID.randomUUID().toString(),
    var provider: String = "google",
    var baseUrl: String = "",
    var apiKey: String = "",
    var textModelId: String = "",
    var audioModelId: String = ""
) {
    companion object {
        fun getDefaultBaseUrl(provider: String): String {
            return when (provider) {
                "google" -> "https://generativelanguage.googleapis.com/v1beta"
                "openai" -> "https://api.openai.com/v1"
                "anthropic" -> "https://api.anthropic.com"
                "ollama" -> "http://10.0.2.2:11434/v1"
                else -> ""
            }
        }

        fun getDefaultTextModelId(provider: String): String {
            return when (provider) {
                "google" -> "gemini-3.6-flash"
                "openai" -> "openai/gpt-5-nano"
                "anthropic" -> "claude-sonnet-5"
                "ollama" -> "gemma4:e4b"
                else -> ""
            }
        }

        fun getDefaultAudioModelId(provider: String): String {
            return when (provider) {
                "google" -> "gemini-3.5-flash"
                "openai" -> "openai/gpt-5.4-nano"
                "anthropic" -> "claude-haiku-4.5"
                "ollama" -> "gemma4:e4b"
                else -> ""
            }
        }
    }
}
