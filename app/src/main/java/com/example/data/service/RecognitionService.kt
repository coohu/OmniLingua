package com.example.data.service

import android.util.Base64
import android.util.Log
import com.aallam.openai.api.chat.ChatCompletionRequest
import com.aallam.openai.api.chat.ChatMessage
import com.aallam.openai.api.chat.ChatRole
import com.aallam.openai.api.http.Timeout
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import com.aallam.openai.client.OpenAIConfig
import com.aallam.openai.client.OpenAIHost
import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.models.messages.Message as AnthropicResponseMessage
import com.anthropic.models.messages.MessageCreateParams
import com.example.data.pref.AppPreferences
import com.example.data.pref.LlmNodeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

data class RecognitionResult(
    val text: String,
    val provider: String,
    val modelUsed: String,
    val isFallbackUsed: Boolean = false,
    val error: String? = null
)

fun normalizeLanguage(lang: String): String {
    if (lang.isBlank()) return "English"
    return when (lang.trim().lowercase()) {
        "japanese", "japan", "jp", "ja", "日语", "日本语", "日文" -> "Japanese"
        "english", "en", "us", "uk", "英语", "英文" -> "English"
        "chinese", "zh", "cn", "中文", "汉语", "普通话" -> "Chinese"
        "french", "fr", "法语", "法文" -> "French"
        "spanish", "es", "西班牙语", "西班牙文" -> "Spanish"
        "german", "de", "德语", "德文" -> "German"
        "korean", "ko", "kr", "韩语", "韩国语", "韩文" -> "Korean"
        "russian", "ru", "俄语", "俄文" -> "Russian"
        "italian", "it", "意大利语", "意大利文" -> "Italian"
        else -> lang.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

interface RecognitionService {
    var targetLanguage: String

    suspend fun recognizeAudio(
        audioBytes: ByteArray,
        language: String = "English",
        mimeType: String = "audio/wav"
    ): RecognitionResult

    suspend fun recognizeAudioWithNode(
        node: LlmNodeConfig,
        audioBytes: ByteArray,
        language: String = "English",
        mimeType: String = "audio/wav"
    ): RecognitionResult
}

class DefaultRecognitionService(
    private val prefs: AppPreferences
) : RecognitionService {

    companion object {
        private const val TAG = "RecognitionService"
    }

    override var targetLanguage: String = "English"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    override suspend fun recognizeAudio(
        audioBytes: ByteArray,
        language: String,
        mimeType: String
    ): RecognitionResult = withContext(Dispatchers.IO) {
        val effectiveLang = normalizeLanguage(if (language != "English") language else targetLanguage)

        if (!prefs.asrSwitch) {
            Log.d(TAG, "asrSwitch is disabled. Using Android system speech recognizer.")
            return@withContext RecognitionResult(
                text = "",
                provider = "system",
                modelUsed = "AndroidSpeechRecognizer",
                isFallbackUsed = true,
                error = "User model ASR disabled by preference"
            )
        }

        val nodes = prefs.getLlmNodes()
        if (nodes.isEmpty()) {
            Log.w(TAG, "No LLM nodes configured for speech recognition. Triggering Android system fallback.")
            return@withContext RecognitionResult(
                text = "",
                provider = "system",
                modelUsed = "AndroidSpeechRecognizer",
                isFallbackUsed = true,
                error = "No LLM nodes configured"
            )
        }

        var lastError = ""
        for (node in nodes) {
            val result = recognizeAudioWithNode(node, audioBytes, effectiveLang, mimeType)
            if (!result.isFallbackUsed && result.text.isNotBlank()) {
                Log.d(TAG, "Audio recognized successfully using ${node.provider} (${result.modelUsed}) for $effectiveLang: ${result.text}")
                return@withContext result
            }
            lastError = result.error ?: "Node ${node.provider} failed"
            Log.w(TAG, "Audio recognition failed for node ${node.provider} (${node.audioModelId}): $lastError")
        }

        // All API nodes failed or returned empty -> Return system fallback recommendation
        Log.w(TAG, "All audioModelId API nodes failed. Falling back to Android system speech recognizer.")
        return@withContext RecognitionResult(
            text = "",
            provider = "system",
            modelUsed = "AndroidSpeechRecognizer",
            isFallbackUsed = true,
            error = "All API nodes failed: $lastError"
        )
    }

    override suspend fun recognizeAudioWithNode(
        node: LlmNodeConfig,
        audioBytes: ByteArray,
        language: String,
        mimeType: String
    ): RecognitionResult = withContext(Dispatchers.IO) {
        val model = node.audioModelId.ifBlank { node.textModelId }
        if (model.isBlank()) {
            Log.w(TAG, "Audio recognition failed: No valid model ID specified for provider ${node.provider}")
            return@withContext RecognitionResult(
                text = "",
                provider = node.provider,
                modelUsed = "",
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
                "google" -> recognizeGoogle(node, apiKey, baseUrl, model, audioBytes, language, mimeType)
                "openai" -> recognizeOpenAi(node, apiKey, baseUrl, model, audioBytes, language)
                "anthropic" -> recognizeAnthropic(node, apiKey, baseUrl, model, audioBytes, language, mimeType)
                "ollama" -> recognizeOllama(node, apiKey, baseUrl, model, audioBytes, language)
                else -> recognizeOpenAi(node, apiKey, baseUrl, model, audioBytes, language)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error executing audioModelId SDK call for ${node.provider}: ${e.message}", e)
            RecognitionResult(
                text = "",
                provider = node.provider,
                modelUsed = model,
                isFallbackUsed = true,
                error = e.localizedMessage ?: e.message
            )
        }
    }

    private suspend fun recognizeGoogle(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        audioBytes: ByteArray,
        language: String,
        mimeType: String
    ): RecognitionResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext RecognitionResult("", node.provider, model, true, "Google API Key missing")
        }

        try {
            val cleanUrl = if (baseUrl.endsWith("/")) baseUrl.dropLast(1) else baseUrl
            val targetUrl = "$cleanUrl/models/$model:generateContent?key=$apiKey"

            val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val promptText = "Transcribe the provided audio accurately into text in $language. Output ONLY the raw transcribed text without markdown or commentary."

            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("inlineData", JSONObject().apply {
                                    put("mimeType", mimeType)
                                    put("data", base64Audio)
                                })
                            })
                            put(JSONObject().apply {
                                put("text", promptText)
                            })
                        })
                    })
                })
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = jsonBody.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(targetUrl)
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(request).execute()
            val responseBodyString = response.body?.string()

            if (response.isSuccessful && !responseBodyString.isNullOrBlank()) {
                val jsonResponse = JSONObject(responseBodyString)
                val text = jsonResponse.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()

                if (!text.isNullOrBlank()) {
                    return@withContext RecognitionResult(text = text, provider = "google", modelUsed = model)
                }
            }

            val err = responseBodyString ?: "HTTP error ${response.code}"
            RecognitionResult("", "google", model, true, err)
        } catch (e: Exception) {
            Log.e(TAG, "Google OkHttp recognition error: ${e.message}", e)
            RecognitionResult("", "google", model, true, e.localizedMessage ?: e.message)
        }
    }

    private suspend fun recognizeOpenAi(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        audioBytes: ByteArray,
        language: String
    ): RecognitionResult {
        return try {
            val formattedBaseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val openAI = OpenAI(
                config = OpenAIConfig(
                    token = if (apiKey.isNotBlank()) apiKey else "openai",
                    host = OpenAIHost(formattedBaseUrl),
                    timeout = Timeout(socket = 30.seconds, request = 30.seconds)
                )
            )

            val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val promptText = "Please transcribe the provided audio in $language. Output ONLY the raw transcribed text without markdown or commentary.\nAudio (base64): $base64Audio"

            val chatMessages = listOf(
                ChatMessage(role = ChatRole.User, content = promptText)
            )

            val request = ChatCompletionRequest(
                model = ModelId(model),
                messages = chatMessages,
                temperature = 0.2
            )

            val completion = openAI.chatCompletion(request)
            val responseText = completion.choices.firstOrNull()?.message?.content?.trim()

            if (!responseText.isNullOrBlank()) {
                RecognitionResult(text = responseText, provider = "openai", modelUsed = model)
            } else {
                RecognitionResult("", "openai", model, true, "Empty response from OpenAI SDK")
            }
        } catch (e: Exception) {
            Log.e(TAG, "OpenAI SDK recognition error: ${e.message}", e)
            RecognitionResult("", "openai", model, true, e.localizedMessage ?: e.message)
        }
    }

    private suspend fun recognizeAnthropic(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        audioBytes: ByteArray,
        language: String,
        mimeType: String
    ): RecognitionResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext RecognitionResult("", node.provider, model, true, "Anthropic API Key missing")
        }

        try {
            val clientBuilder = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
            if (baseUrl.isNotBlank() && !baseUrl.contains("api.anthropic.com")) {
                clientBuilder.baseUrl(baseUrl)
            }
            val client: AnthropicClient = clientBuilder.build()

            val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val prompt = "Please transcribe the provided audio in $language word for word. Output ONLY the raw transcribed text without commentary.\nAudio (base64 $mimeType): $base64Audio"

            val paramsBuilder = MessageCreateParams.builder()
                .model(model)
                .maxTokens(1024)
                .addUserMessage(prompt)

            val response: AnthropicResponseMessage = client.messages().create(paramsBuilder.build())
            val firstBlock = response.content().firstOrNull()
            val textContent = firstBlock?.text()?.map { it.text() }?.orElse(null)
                ?: firstBlock?.toString()

            if (!textContent.isNullOrBlank()) {
                RecognitionResult(text = textContent.trim(), provider = "anthropic", modelUsed = model)
            } else {
                RecognitionResult("", "anthropic", model, true, "Empty response from Anthropic SDK")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Anthropic SDK recognition error: ${e.message}", e)
            RecognitionResult("", "anthropic", model, true, e.localizedMessage ?: e.message)
        }
    }

    private suspend fun recognizeOllama(
        node: LlmNodeConfig,
        apiKey: String,
        baseUrl: String,
        model: String,
        audioBytes: ByteArray,
        language: String
    ): RecognitionResult {
        return try {
            val formattedBaseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val openAI = OpenAI(
                config = OpenAIConfig(
                    token = if (apiKey.isNotBlank()) apiKey else "ollama",
                    host = OpenAIHost(formattedBaseUrl),
                    timeout = Timeout(socket = 30.seconds, request = 30.seconds)
                )
            )

            val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val promptText = "Please transcribe the provided audio in $language. Output ONLY the raw transcribed text without markdown or commentary.\nAudio (base64): $base64Audio"

            val chatMessages = listOf(
                ChatMessage(role = ChatRole.User, content = promptText)
            )

            val request = ChatCompletionRequest(
                model = ModelId(model),
                messages = chatMessages,
                temperature = 0.2
            )

            val completion = openAI.chatCompletion(request)
            val responseText = completion.choices.firstOrNull()?.message?.content?.trim()

            if (!responseText.isNullOrBlank()) {
                RecognitionResult(text = responseText, provider = "ollama", modelUsed = model)
            } else {
                RecognitionResult("", "ollama", model, true, "Empty response from Ollama SDK")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ollama SDK recognition error: ${e.message}", e)
            RecognitionResult("", "ollama", model, true, e.localizedMessage ?: e.message)
        }
    }
}
