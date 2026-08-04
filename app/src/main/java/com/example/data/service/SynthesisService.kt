package com.example.data.service

import android.util.Log
import com.aallam.openai.api.audio.SpeechRequest
import com.aallam.openai.api.audio.SpeechResponseFormat
import com.aallam.openai.api.audio.Voice
import com.aallam.openai.api.http.Timeout
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import com.aallam.openai.client.OpenAIConfig
import com.aallam.openai.client.OpenAIHost
import com.example.data.pref.AppPreferences
import com.example.data.pref.LlmNodeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

data class SynthesisResult(
    val audioBytes: ByteArray? = null,
    val provider: String,
    val modelUsed: String,
    val isFallbackUsed: Boolean = false,
    val error: String? = null
)

interface SynthesisService {
    suspend fun synthesizeSpeech(
        text: String,
        language: String = "English",
        speed: Float = 1.0f,
        pitch: Float = 1.0f
    ): SynthesisResult

    suspend fun synthesizeSpeechWithNode(
        node: LlmNodeConfig,
        text: String,
        language: String = "English",
        speed: Float = 1.0f,
        pitch: Float = 1.0f
    ): SynthesisResult
}

class DefaultSynthesisService(
    private val prefs: AppPreferences
) : SynthesisService {

    companion object {
        private const val TAG = "SynthesisService"
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    override suspend fun synthesizeSpeech(
        text: String,
        language: String,
        speed: Float,
        pitch: Float
    ): SynthesisResult = withContext(Dispatchers.IO) {
        if (!prefs.ttsSwitch) {
            Log.d(TAG, "ttsSwitch is disabled. Using Android system TextToSpeech.")
            return@withContext SynthesisResult(
                provider = "system",
                modelUsed = "AndroidTextToSpeech",
                isFallbackUsed = true,
                error = "User model TTS disabled by preference"
            )
        }

        val nodes = prefs.getLlmNodes()
        if (nodes.isEmpty()) {
            Log.w(TAG, "No LLM nodes configured for speech synthesis. Falling back to Android system TextToSpeech.")
            return@withContext SynthesisResult(
                provider = "system",
                modelUsed = "AndroidTextToSpeech",
                isFallbackUsed = true,
                error = "No LLM nodes configured"
            )
        }

        var lastError = ""
        for (node in nodes) {
            val result = synthesizeSpeechWithNode(node, text, language, speed, pitch)
            if (!result.isFallbackUsed && result.audioBytes != null && result.audioBytes.isNotEmpty()) {
                Log.d(TAG, "Speech synthesized successfully using ${node.provider} (${result.modelUsed})")
                return@withContext result
            }
            lastError = result.error ?: "Node ${node.provider} TTS failed"
            Log.w(TAG, "Speech synthesis failed for node ${node.provider} (${node.audioModelId}): $lastError")
        }

        Log.w(TAG, "All LLM nodes failed for TTS synthesis. Falling back to Android system TextToSpeech.")
        return@withContext SynthesisResult(
            provider = "system",
            modelUsed = "AndroidTextToSpeech",
            isFallbackUsed = true,
            error = "All API nodes failed: $lastError"
        )
    }

    override suspend fun synthesizeSpeechWithNode(
        node: LlmNodeConfig,
        text: String,
        language: String,
        speed: Float,
        pitch: Float
    ): SynthesisResult = withContext(Dispatchers.IO) {
        val model = node.ttsModelId
        if (model.isBlank()) {
            return@withContext SynthesisResult(
                provider = node.provider,
                modelUsed = model,
                isFallbackUsed = true,
                error = "Model ID is missing or empty for provider: ${node.provider}"
            )
        }
        val baseUrl = node.baseUrl.ifBlank { LlmNodeConfig.getDefaultBaseUrl(node.provider) }
        val apiKey = if (node.provider == "google" && node.apiKey.isBlank()) {
            prefs.getEffectiveGoogleApiKey()
        } else node.apiKey

        try {
            when (node.provider.lowercase()) {
                "openai", "ollama" -> synthesizeOpenAiSdk(node, apiKey, baseUrl, model, text, speed)
                "google" -> synthesizeGoogleOkHttp(node, apiKey, baseUrl, model, text, speed)
                "anthropic" -> synthesizeAnthropicOkHttp(node, apiKey, baseUrl, model, text, speed)
                else -> synthesizeOkHttp(node, apiKey, baseUrl, model, text, speed)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error executing TTS synthesis for ${node.provider}: ${e.message}", e)
            SynthesisResult(
                provider = node.provider,
                modelUsed = model,
                isFallbackUsed = true,
                error = e.localizedMessage ?: e.message
            )
        }
    }

    private suspend fun synthesizeOpenAiSdk(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        text: String,
        speed: Float
    ): SynthesisResult = withContext(Dispatchers.IO) {
        try {
            val formattedBaseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val openAI = OpenAI(
                config = OpenAIConfig(
                    token = if (apiKey.isNotBlank()) apiKey else "openai",
                    host = OpenAIHost(formattedBaseUrl),
                    timeout = Timeout(socket = 30.seconds, request = 30.seconds)
                )
            )

            val speechRequest = SpeechRequest(
                model = ModelId(model.ifBlank { "tts-1" }),
                input = text,
                voice = Voice("alloy"),
                responseFormat = SpeechResponseFormat("mp3"),
                speed = speed.toDouble().coerceIn(0.25, 4.0)
            )

            val audioBytes = openAI.speech(speechRequest)

            if (audioBytes.isNotEmpty()) {
                SynthesisResult(
                    audioBytes = audioBytes,
                    provider = node.provider,
                    modelUsed = model
                )
            } else {
                SynthesisResult(
                    provider = node.provider,
                    modelUsed = model,
                    isFallbackUsed = true,
                    error = "Empty audio output from OpenAI SDK"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "OpenAI SDK TTS error: ${e.message}", e)
            SynthesisResult(
                provider = node.provider,
                modelUsed = model,
                isFallbackUsed = true,
                error = e.localizedMessage ?: e.message
            )
        }
    }

    private suspend fun synthesizeGoogleOkHttp(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        text: String,
        speed: Float
    ): SynthesisResult = withContext(Dispatchers.IO) {
        synthesizeOkHttp(node, apiKey, baseUrl, model, text, speed)
    }

    private suspend fun synthesizeAnthropicOkHttp(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        text: String,
        speed: Float
    ): SynthesisResult = withContext(Dispatchers.IO) {
        synthesizeOkHttp(node, apiKey, baseUrl, model, text, speed)
    }

    private suspend fun synthesizeOkHttp(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        text: String,
        speed: Float
    ): SynthesisResult = withContext(Dispatchers.IO) {
        val cleanUrl = if (baseUrl.endsWith("/")) baseUrl.dropLast(1) else baseUrl
        val targetUrl = "$cleanUrl/audio/speech"

        try {
            val jsonBody = JSONObject().apply {
                put("model", model.ifBlank { "tts-1" })
                put("input", text)
                put("voice", "alloy")
                put("response_format", "mp3")
                put("speed", speed.toDouble().coerceIn(0.25, 4.0))
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBuilder = Request.Builder()
                .url(targetUrl)
                .post(jsonBody.toString().toRequestBody(mediaType))

            if (apiKey.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer $apiKey")
            }

            val response = okHttpClient.newCall(requestBuilder.build()).execute()
            val responseBytes = response.body?.bytes()

            if (response.isSuccessful && responseBytes != null && responseBytes.isNotEmpty()) {
                SynthesisResult(
                    audioBytes = responseBytes,
                    provider = node.provider,
                    modelUsed = model
                )
            } else {
                val err = response.body?.string()?.ifBlank { null } ?: "HTTP ${response.code}: ${response.message}"
                SynthesisResult(provider = node.provider, modelUsed = model, isFallbackUsed = true, error = err)
            }
        } catch (e: Exception) {
            Log.e(TAG, "OkHttp TTS error for ${node.provider}: ${e.message}", e)
            SynthesisResult(provider = node.provider, modelUsed = model, isFallbackUsed = true, error = e.localizedMessage ?: e.message)
        }
    }
}

