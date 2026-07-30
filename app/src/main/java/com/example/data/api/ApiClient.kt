package com.example.data.api
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

// --- Gemini Models ---
@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
    @Json(name = "tools") val tools: List<GeminiTool>? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)
@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "role") val role: String? = null,
    @Json(name = "parts") val parts: List<GeminiPart>
)
@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: GeminiInlineData? = null,
    @Json(name = "functionCall") val functionCall: GeminiFunctionCall? = null
)

@JsonClass(generateAdapter = true)
data class GeminiFunctionCall(
    @Json(name = "name") val name: String,
    @Json(name = "args") val args: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "temperature") val temperature: Float? = null,
    @Json(name = "responseMimeType") val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiTool(
    @Json(name = "functionDeclarations") val functionDeclarations: List<GeminiFunctionDeclaration>
)

@JsonClass(generateAdapter = true)
data class GeminiFunctionDeclaration(
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String,
    @Json(name = "parameters") val parameters: GeminiParameters? = null
)

@JsonClass(generateAdapter = true)
data class GeminiParameters(
    @Json(name = "type") val type: String = "OBJECT",
    @Json(name = "properties") val properties: Map<String, GeminiProperty>,
    @Json(name = "required") val required: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class GeminiProperty(
    @Json(name = "type") val type: String,
    @Json(name = "description") val description: String
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent? = null
)
// Ollama Models
@JsonClass(generateAdapter = true)
data class OllamaRequest(
    @Json(name = "model") val model: String,
    @Json(name = "messages") val messages: List<OpenAiMessage>,
    @Json(name = "stream") val stream: Boolean? = false,
)

@JsonClass(generateAdapter = true)
data class OllamaResponse(
    @Json(name = "message") val message: OpenAiMessage? = null
)
// --- OpenAI  ---

@JsonClass(generateAdapter = true)
data class OpenAiRequest(
    @Json(name = "model") val model: String,
    @Json(name = "messages") val messages: List<OpenAiMessage>,
    @Json(name = "temperature") val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class OpenAiMessage(
    @Json(name = "role") val role: String, // "system", "user", "assistant"
    @Json(name = "content") val content: String
)

@JsonClass(generateAdapter = true)
data class OpenAiResponse(
    @Json(name = "id") val id: String? = null,
    @Json(name = "choices") val choices: List<OpenAiChoice>? = null
)

@JsonClass(generateAdapter = true)
data class OpenAiChoice(
    @Json(name = "message") val message: OpenAiMessage? = null
)


// --- Anthropic Models ---

@JsonClass(generateAdapter = true)
data class AnthropicRequest(
    @Json(name = "model") val model: String,
    @Json(name = "max_tokens") val maxTokens: Int = 6000,
    @Json(name = "messages") val messages: List<AnthropicMessage>,
    @Json(name = "system") val system: String? = null,
    @Json(name = "temperature") val temperature: Float? = null,
    @Json(name = "stream") val stream: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class AnthropicMessage(
    @Json(name = "role") val role: String, // "user", "assistant"
    @Json(name = "content") val content: String // 如果只传纯文本，写 String 是最简便的
)

@JsonClass(generateAdapter = true)
data class AnthropicResponse(
    @Json(name = "id") val id: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "role") val role: String? = null,
    @Json(name = "model") val model: String? = null,
    @Json(name = "content") val content: List<AnthropicContent>? = null,
    @Json(name = "stop_reason") val stopReason: String? = null,
    @Json(name = "usage") val usage: AnthropicUsage? = null
)

@JsonClass(generateAdapter = true)
data class AnthropicContent(
    @Json(name = "type") val type: String? = null, // "text", "thinking", 等
    @Json(name = "text") val text: String? = null,
    @Json(name = "thinking") val thinking: String? = null // 兼容思考模型的返回字段
)

@JsonClass(generateAdapter = true)
data class AnthropicUsage(
    @Json(name = "input_tokens") val inputTokens: Int? = null,
    @Json(name = "output_tokens") val outputTokens: Int? = null
)

// --- Audio Transcription Response ---
@JsonClass(generateAdapter = true)
data class OpenAiTranscriptionResponse(
    @Json(name = "text") val text: String? = null
)
// --- API Services ---

interface UniversalApi {
    // Gemini
    @POST
    suspend fun generateGeminiContent(
        @Url url: String,
        @Body request: GeminiRequest
    ): Response<GeminiResponse>

    // Ollama
    @POST
    suspend fun generateOllamaContent(
        @Url url: String,
        @Header("Authorization") authHeader: String?,
        @Body request: OllamaRequest
    ): Response<OllamaResponse>
}


object ApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS) // Use robust connection timeouts
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    val universalService: UniversalApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://localhost/") // Dummy base URL, we use @Url dynamic paths
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(UniversalApi::class.java)
    }
}
