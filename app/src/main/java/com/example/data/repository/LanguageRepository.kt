package com.example.data.repository

import android.content.Context
import android.util.Log
import com.aallam.openai.api.chat.ChatCompletionRequest
import com.aallam.openai.api.chat.ChatMessage
import com.aallam.openai.api.chat.ChatRole
import com.aallam.openai.api.http.Timeout
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import com.aallam.openai.client.OpenAIConfig
import com.aallam.openai.client.OpenAIHost
import com.example.data.api.*
import com.example.data.db.*
import com.example.data.pref.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import com.example.data.pref.LlmNodeConfig
import kotlin.time.Duration.Companion.seconds
import com.anthropic.models.messages.Message as AnthropicResponseMessage
import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.models.messages.MessageCreateParams
import com.example.data.service.DefaultRecognitionService
import com.example.data.service.DefaultSynthesisService
import com.example.data.service.RecognitionService
import com.example.data.service.SynthesisService

import com.example.data.service.ModelFetcherService
import kotlinx.coroutines.flow.flowOf

data class LlmResult(
    val replyText: String,
    val finalProvider: String,
    val fallbackTriggered: Boolean,
    val rawResponse: String,
    val error: String? = null
)

class LanguageRepository(
    context: Context,
    private val sessionDao: SessionDao,
    private val messageDao: MessageDao,
    private val flashcardDao: FlashcardDao,
    private val reportDao: ReportDao,
    private val modelInfoDao: ModelInfoDao? = null
) {
    private val prefs = AppPreferences(context)
    val recognitionService: RecognitionService = DefaultRecognitionService(prefs)
    val synthesisService: SynthesisService = DefaultSynthesisService(prefs)
    val modelFetcherService = ModelFetcherService()

    // Temporarily cached active configuration (in-memory only, resets on app restart)
    @Volatile
    private var activeConfigNodeId: String? = null

    // Room DB getters
    val allSessions: Flow<List<Session>> = sessionDao.getAllSessions()
    val allFlashcards: Flow<List<Flashcard>> = flashcardDao.getAllFlashcards()
    val allReports: Flow<List<CorrectionReport>> = reportDao.getAllReports()

    fun getModelsForBaseUrl(baseUrl: String): Flow<List<ModelInfo>> {
        return modelInfoDao?.getModelsForBaseUrl(baseUrl) ?: flowOf(emptyList())
    }

    suspend fun fetchAndCacheModels(baseUrl: String, apiKey: String, provider: String): List<ModelInfo> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) return@withContext emptyList()
        val fetched = modelFetcherService.fetchModelsFromBaseUrl(baseUrl, apiKey, provider)
        if (fetched.isNotEmpty() && modelInfoDao != null) {
            modelInfoDao.insertModels(fetched)
        }
        fetched
    }

    fun getMessagesForSession(sessionId: Long): Flow<List<Message>> = messageDao.getMessagesForSession(sessionId)
    fun getReportsForSession(sessionId: Long): Flow<List<CorrectionReport>> = reportDao.getReportsForSession(sessionId)

    suspend fun createSession(title: String, language: String, difficulty: String): Long = withContext(Dispatchers.IO) {
        val systemPrompt = buildSystemPrompt(language, difficulty)
        val session = Session(
            title = title,
            targetLanguage = language,
            difficultyLevel = difficulty,
            systemPrompt = systemPrompt
        )
        sessionDao.insertSession(session)
    }

    suspend fun updateSessionPrompt(sessionId: Long, language: String, difficulty: String) = withContext(Dispatchers.IO) {
        sessionDao.getSessionById(sessionId)?.let { session ->
            val updated = session.copy(
                targetLanguage = language,
                difficultyLevel = difficulty,
                systemPrompt = buildSystemPrompt(language, difficulty)
            )
            sessionDao.insertSession(updated)
        }
    }

    suspend fun deleteSession(sessionId: Long) = withContext(Dispatchers.IO) {
        messageDao.deleteMessagesForSession(sessionId)
        sessionDao.deleteSession(sessionId)
    }

    suspend fun addMessage(message: Message): Long = withContext(Dispatchers.IO) {
        messageDao.insertMessage(message)
    }

    suspend fun addFlashcard(flashcard: Flashcard): Long = withContext(Dispatchers.IO) {
        flashcardDao.insertFlashcard(flashcard)
    }

    suspend fun deleteFlashcard(id: Long) = withContext(Dispatchers.IO) {
        flashcardDao.deleteFlashcard(id)
    }

    // System Prompt builder
    private fun buildSystemPrompt(language: String, difficulty: String): String {
        return """
            You are ${prefs.characterName}, an advanced AI Language Tutor. Your role is to help the user practice their target language ($language) at $difficulty level.
            Converse in a natural, friendly, and helpful manner. Keep your responses brief and conversational (max 2-3 sentences), mimicking a real chat partner.
            Always use standard vocabulary suitable for $difficulty level.
            ${prefs.characterDesc}
            At the very end of your response, you MUST append a parsing metadata section separated by a line with exactly "---":
            ---
            [Translation]: Your reply translated to user's native language (Chinese/English).
            [Phonetic]: IPA phonetic guide or spelling tip for key words in your reply.
            [Corrections]: (Optional) If the user's previous message had grammatical, spelling, or phrasing mistakes, point them out gently here. Format: "Incorrect phrase" -> "Correct phrase" (Explanation).
            [Flashcard]: (Optional) Identify 1-2 useful new vocabulary words from this exchange. Format: "word | definition | translation | example sentence".

            Additionally, you support CUI (Conversational User Interface) commands. If the user explicitly asks to change practice language (e.g., "我现在想练习日语", "switch practice language to Japanese"), difficulty, or save/exit:
            - To change practice language, output: [COMMAND_SWITCH_LANGUAGE: TargetLanguage] (e.g., Japanese, English, French, Spanish, Chinese)
            - Warmly confirm the language switch in your clean reply (e.g., "切换练习语言到日语成功" / "Switch practice language to Japanese successful").
            [COMMAND_ADJUST_DIFFICULTY: Level] (e.g., Beginner, Intermediate, Advanced)
            [COMMAND_SAVE_SESSION: SessionTitle]
        """.trimIndent()
    }

    suspend fun sendMessageToLlm(
        sessionId: Long,
        userMessage: String,
        history: List<Message>
    ): LlmResult = withContext(Dispatchers.IO) {
        val session = sessionDao.getSessionById(sessionId) ?: throw IllegalArgumentException("Session not found")
        val nodes = prefs.getLlmNodes()

        if (nodes.isEmpty()) {
            return@withContext LlmResult(
                replyText = "Error: No LLM model nodes configured. Please add a model node in Settings.",
                finalProvider = "unknown",
                fallbackTriggered = false,
                rawResponse = "",
                error = "No nodes available"
            )
        }

        // 1. Try Cached active configuration node first
        val cachedId = activeConfigNodeId
        if (cachedId != null) {
            val cachedNode = nodes.find { it.id == cachedId }
            if (cachedNode != null) {
                Log.d("OmniLingua", "Using cached active node #${nodes.indexOf(cachedNode) + 1} (${cachedNode.provider} / ${cachedNode.textModelId})")
                try {
                    val result = executeCallForNode(cachedNode, session.systemPrompt, history, userMessage)
                    if (!result.isError) {
                        return@withContext LlmResult(
                            replyText = result.text,
                            finalProvider = cachedNode.provider,
                            fallbackTriggered = false,
                            rawResponse = result.text
                        )
                    } else {
                        Log.w("OmniLingua", "Cached active node failed: ${result.errorMsg}. Resetting cache and trying sequential scan...")
                        activeConfigNodeId = null
                    }
                } catch (e: Exception) {
                    Log.e("OmniLingua", "Cached active node threw exception: ${e.message}. Resetting cache...")
                    activeConfigNodeId = null
                }
            } else {
                activeConfigNodeId = null
            }
        }

        // 2. Sequential scanning across configured nodes in order
        var lastErrorMsg = "No LLM nodes reachable"
        for ((index, node) in nodes.withIndex()) {
            val effectiveModel = node.textModelId.ifBlank { if (node.provider == "google") "gemini-3.6-flash" else "gpt-4o" }
            Log.d("OmniLingua", "Sequential attempt node #${index + 1}: ${node.provider} with model $effectiveModel")
            try {
                val result = executeCallForNode(node, session.systemPrompt, history, userMessage)
                if (!result.isError) {
                    Log.d("OmniLingua", "Successfully connected to node #${index + 1} (${node.provider} / $effectiveModel). Caching active node ID.")
                    activeConfigNodeId = node.id
                    return@withContext LlmResult(
                        replyText = result.text,
                        finalProvider = node.provider,
                        fallbackTriggered = index > 0,
                        rawResponse = result.text
                    )
                } else {
                    lastErrorMsg = result.errorMsg ?: "Error from node #${index + 1} (${node.provider})"
                }
            } catch (e: Exception) {
                lastErrorMsg = e.message ?: "Exception calling node #${index + 1} (${node.provider})"
                Log.e("OmniLingua", "Node #${index + 1} call failed: $lastErrorMsg")
            }
        }

        // If all nodes failed
        return@withContext LlmResult(
            replyText = "Error: Failed to connect to any language learning model nodes. Please check your API keys and internet connection in Settings.",
            finalProvider = "unknown",
            fallbackTriggered = false,
            rawResponse = "",
            error = lastErrorMsg
        )
    }

    private suspend fun executeCallForNode(
        node: LlmNodeConfig,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String
    ): LlmResponseRaw {
        val model = node.textModelId.ifBlank { if (node.provider == "google") "gemini-3.6-flash" else "gpt-4o" }
        val baseUrl = node.baseUrl.ifEmpty { LlmNodeConfig.getDefaultBaseUrl(node.provider) }
        Log.d("executeCallForNode", node.toString())
        return when (node.provider) {
            "google" -> {
                val key = if (node.apiKey.isNotEmpty()) node.apiKey else prefs.getEffectiveGoogleApiKey()
                callGoogleGemini(model, systemInstruction, history, newPrompt, baseUrl, key)
            }
            "openai" -> {
                callOpenAi(model, systemInstruction, history, newPrompt, baseUrl, node.apiKey)
            }
            "anthropic" -> {
                callAnthropic(model, systemInstruction, history, newPrompt, baseUrl, node.apiKey)
            }
            "ollama" -> {
                callOllama(model, systemInstruction, history, newPrompt, baseUrl, if (node.apiKey.isEmpty()) "ollama" else node.apiKey)
            }
            else -> LlmResponseRaw("Unknown provider", true, "Unknown provider configured")
        }
    }
    private data class LlmResponseRaw(
        val text: String,
        val isError: Boolean,
        val errorMsg: String? = null
    )

    private suspend fun callGoogleGemini(
        model: String,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String,
        baseUrl: String,
        apiKey: String
    ): LlmResponseRaw {
        if (apiKey.isEmpty()) {
            return LlmResponseRaw("Missing API Key", true, "Google API Key is not set in settings or secrets panel.")
        }

        return try {
            val url = if (baseUrl.endsWith("/")) "${baseUrl}models/$model:generateContent?key=$apiKey" else "$baseUrl/models/$model:generateContent?key=$apiKey"
            val contents = mutableListOf<GeminiContent>()
            history.forEach { msg ->
                val roleName = if (msg.role == "user") "user" else "model"
                contents.add(GeminiContent(role = roleName, parts = listOf(GeminiPart(text = msg.text))))
            }
            contents.add(GeminiContent(role = "user", parts = listOf(GeminiPart(text = newPrompt))))
            val request = GeminiRequest(
                contents = contents,
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemInstruction))),
                generationConfig = GeminiGenerationConfig(temperature = 0.7f)
            )

            val response = ApiClient.universalService.generateGeminiContent(url, request)
            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (text != null) {
                    return LlmResponseRaw(text, false)
                }
            }
            val code = response.code()
            val errorBody = response.errorBody()?.string() ?: ""
            val errorString = "HTTP $code: ${response.message()} $errorBody".trim()
            LlmResponseRaw("Error: $errorString", true, errorString)
        } catch (e: Exception) {
            Log.e("callGoogleGemini", "Exception: ${e.stackTraceToString()}")
            val msg = e.message ?: e.toString()
            LlmResponseRaw("Error: $msg", true, msg)
        }
    }

    private suspend fun callOpenAi(
        model: String,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String,
        baseUrl: String,
        apiKey: String
    ): LlmResponseRaw {
        if (apiKey.isBlank()) {
            return LlmResponseRaw("Missing API Key", true, "OpenAI API Key is not set in settings.")
        }
        return try {
            val cleanUrl = baseUrl.trim().trimEnd('/')
            val targetHost = when {
                cleanUrl.isBlank() -> "https://api.openai.com/v1/"
                cleanUrl.endsWith("/chat/completions") -> {
                    cleanUrl.removeSuffix("/chat/completions").trimEnd('/') + "/"
                }
                cleanUrl.endsWith("/v1") -> "$cleanUrl/"
                else -> "$cleanUrl/v1/"
            }
            val openAI = OpenAI(
                config = OpenAIConfig(
                    token = apiKey.trim(),
                    host = OpenAIHost(targetHost),
                    timeout = Timeout(socket = 40.seconds, request = 40.seconds)
                )
            )
            val chatMessages = mutableListOf<ChatMessage>()
            if (systemInstruction.isNotBlank()) {
                chatMessages.add(ChatMessage(role = ChatRole.System, content = systemInstruction))
            }
            history.forEach { msg ->
                val role = if (msg.role == "user") ChatRole.User else ChatRole.Assistant
                chatMessages.add(ChatMessage(role = role, content = msg.text))
            }
            chatMessages.add(ChatMessage(role = ChatRole.User, content = newPrompt))
            val request = ChatCompletionRequest(
                model = ModelId(model),
                messages = chatMessages,
                temperature = 0.7
            )
            val completion = openAI.chatCompletion(request)
            val responseText = completion.choices.firstOrNull()?.message?.content
            if (!responseText.isNullOrBlank()) {
                LlmResponseRaw(responseText, false)
            } else {
                LlmResponseRaw("Error: Empty response from OpenAI model", true, "No content returned")
            }
        } catch (e: Exception) {
            Log.e("callOpenAi", "SDK Exception: ${e.stackTraceToString()}")
            val msg = e.message ?: e.toString()
            LlmResponseRaw("Error: $msg", true, msg)
        }
    }

    private suspend fun callAnthropic(
        model: String,
        systemInstruction: String,
        history: List<com.example.data.db.Message>,
        newPrompt: String,
        baseUrl: String,
        apiKey: String
    ): LlmResponseRaw = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext LlmResponseRaw("Missing API Key", true, "Anthropic API Key is not set in settings.")
        }
        try {
            val cleanUrl = baseUrl.trim().trimEnd('/')
            val url = when {
                cleanUrl.isBlank() -> "https://api.anthropic.com/"
                cleanUrl.endsWith("/messages") -> {
                    val stripped = cleanUrl.removeSuffix("/messages").trimEnd('/')
                    if (stripped.endsWith("/v1")) {
                        stripped.removeSuffix("/v1").trimEnd('/') + "/"
                    } else {
                        "$stripped/"
                    }
                }
                cleanUrl.endsWith("/v1") -> {
                    cleanUrl.removeSuffix("/v1").trimEnd('/') + "/"
                }
                else -> "$cleanUrl/"
            }
            val clientBuilder = AnthropicOkHttpClient.builder().apiKey(apiKey.trim())
            clientBuilder.baseUrl(url)
            val client: AnthropicClient = clientBuilder.build()
            val paramsBuilder = MessageCreateParams.builder()
                .model(model)
                .maxTokens(4096L)
            if (systemInstruction.isNotBlank()) {
                paramsBuilder.system(systemInstruction)
            }
            history.forEach { msg ->
                if (msg.role == "user") {
                    paramsBuilder.addUserMessage(msg.text)
                } else {
                    paramsBuilder.addAssistantMessage(msg.text)
                }
            }
            paramsBuilder.addUserMessage(newPrompt)
            val response: AnthropicResponseMessage = client.messages().create(paramsBuilder.build())
            val responseText = response.content().asSequence()
                .mapNotNull { block ->
                    if (block.isText()) {
                        block.asText().text()
                    } else {
                        null
                    }
                }
                .joinToString("\n")

            if (responseText.isNotBlank()) {
                LlmResponseRaw(responseText, false)
            } else {
                LlmResponseRaw("Error: Empty response from Anthropic API", true, "No content returned")
            }
        } catch (e: Exception) {
            Log.e("callAnthropic", "Exception: ${e.stackTraceToString()}")
            val msg = e.message ?: e.toString()
            LlmResponseRaw("Error: $msg", true, msg)
        }
    }

    private suspend fun callOllama(
        model: String,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String,
        baseUrl: String,
        apiKey: String
    ): LlmResponseRaw {
        return try {
            val authHeader = if (apiKey.isNotEmpty()) "Bearer $apiKey" else null
            var cleanUrl = baseUrl.trimEnd('/')
            // If the base URL ends with /v1, strip it for native /api/chat
            if (cleanUrl.endsWith("/v1")) {
                cleanUrl = cleanUrl.removeSuffix("/v1").trimEnd('/')
            }

            val url = when {
                cleanUrl.endsWith("/api/chat") -> cleanUrl
                cleanUrl.endsWith("/api") -> "$cleanUrl/chat"
                else -> "$cleanUrl/api/chat"
            }
            val messages = mutableListOf<OpenAiMessage>()
            messages.add(OpenAiMessage("system", systemInstruction))
            history.forEach { msg ->
                val roleName = if (msg.role == "user") "user" else "assistant"
                messages.add(OpenAiMessage(roleName, msg.text))
            }
            messages.add(OpenAiMessage("user", newPrompt))
            val request = OllamaRequest(
                model = model,
                messages = messages,
                stream = false
            )
            val response = ApiClient.universalService.generateOllamaContent(url, authHeader, request)
            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.message?.content
                if (text != null) {
                    return LlmResponseRaw(text, false)
                }
            }
            val code = response.code()
            val errorBody = response.errorBody()?.string() ?: ""
            val errorString = "HTTP $code: ${response.message()} $errorBody".trim()
            LlmResponseRaw("Error: $errorString", true, errorString)
        } catch (e: Exception) {
            Log.e("callOllama", "Exception: ${e.stackTraceToString()}")
            val msg = e.message ?: e.toString()
            LlmResponseRaw("Error: $msg", true, msg)
        }
    }

    data class ParsedLlmResponse(
        val cleanReply: String,
        val translation: String?,
        val phonetic: String?,
        val corrections: List<CorrectionItem>,
        val flashcards: List<FlashcardItem>,
        val commandLanguage: String?,
        val commandDifficulty: String?,
        val commandSaveTitle: String?
    )

    data class CorrectionItem(val original: String, val corrected: String, val explanation: String)
    data class FlashcardItem(val word: String, val phonetic: String?, val definition: String, val translation: String, val context: String?)

    fun parseResponse(rawText: String): ParsedLlmResponse {
        val parts = rawText.split("---")
        val cleanReply = parts[0].trim()

        var translation: String? = null
        var phonetic: String? = null
        val corrections = mutableListOf<CorrectionItem>()
        val flashcards = mutableListOf<FlashcardItem>()

        var commandLanguage: String? = null
        var commandDifficulty: String? = null
        var commandSaveTitle: String? = null

        if (parts.size > 1) {
            val metadataSection = parts.subList(1, parts.size).joinToString("---")
            val lines = metadataSection.lines()

            lines.forEach { line ->
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("[Translation]:") -> {
                        translation = trimmed.substringAfter("[Translation]:").trim()
                    }
                    trimmed.startsWith("[Phonetic]:") -> {
                        phonetic = trimmed.substringAfter("[Phonetic]:").trim()
                    }
                    trimmed.startsWith("[Corrections]:") -> {
                        val correctionText = trimmed.substringAfter("[Corrections]:").trim()
                        if (correctionText.isNotEmpty() && correctionText != "None" && correctionText != "无") {
                            // Format expected: "original" -> "corrected" (explanation)
                            val arrowSplit = correctionText.split("->")
                            if (arrowSplit.size > 1) {
                                val orig = arrowSplit[0].replace("\"", "").trim()
                                val afterArrow = arrowSplit[1]
                                val parenIndex = afterArrow.indexOf("(")
                                val corr = if (parenIndex != -1) {
                                    afterArrow.substring(0, parenIndex).replace("\"", "").trim()
                                } else {
                                    afterArrow.replace("\"", "").trim()
                                }
                                val expl = if (parenIndex != -1) {
                                    afterArrow.substring(parenIndex + 1).replace(")", "").trim()
                                } else {
                                    "Grammar Correction"
                                }
                                corrections.add(CorrectionItem(orig, corr, expl))
                            } else {
                                corrections.add(CorrectionItem("Incorrect phrase", "Correct phrase", correctionText))
                            }
                        }
                    }
                    trimmed.startsWith("[Flashcard]:") -> {
                        val cardText = trimmed.substringAfter("[Flashcard]:").trim()
                        if (cardText.isNotEmpty() && cardText != "None" && cardText != "无") {
                            // Format expected: "word | definition | translation | example sentence"
                            val pipeSplit = cardText.split("|")
                            if (pipeSplit.size >= 3) {
                                val word = pipeSplit[0].trim()
                                val definition = pipeSplit[1].trim()
                                val trans = pipeSplit[2].trim()
                                val context = if (pipeSplit.size > 3) pipeSplit[3].trim() else null
                                flashcards.add(FlashcardItem(word, null, definition, trans, context))
                            }
                        }
                    }
                    trimmed.startsWith("[COMMAND_SWITCH_LANGUAGE:") || trimmed.startsWith("[COMMAND:LANGUAGE=") || trimmed.startsWith("[COMMAND_LANGUAGE:") -> {
                        val rawLang = when {
                            trimmed.startsWith("[COMMAND_SWITCH_LANGUAGE:") -> trimmed.substringAfter("[COMMAND_SWITCH_LANGUAGE:").substringBefore("]").trim()
                            trimmed.startsWith("[COMMAND:LANGUAGE=") -> trimmed.substringAfter("[COMMAND:LANGUAGE=").substringBefore("]").trim()
                            else -> trimmed.substringAfter("[COMMAND_LANGUAGE:").substringBefore("]").trim()
                        }
                        commandLanguage = com.example.data.service.normalizeLanguage(rawLang)
                    }
                    trimmed.startsWith("[COMMAND_ADJUST_DIFFICULTY:") -> {
                        commandDifficulty = trimmed.substringAfter("[COMMAND_ADJUST_DIFFICULTY:").substringBefore("]").trim()
                    }
                    trimmed.startsWith("[COMMAND_SAVE_SESSION:") -> {
                        commandSaveTitle = trimmed.substringAfter("[COMMAND_SAVE_SESSION:").substringBefore("]").trim()
                    }
                }
            }
        }

        return ParsedLlmResponse(
            cleanReply = cleanReply,
            translation = translation,
            phonetic = phonetic,
            corrections = corrections,
            flashcards = flashcards,
            commandLanguage = commandLanguage,
            commandDifficulty = commandDifficulty,
            commandSaveTitle = commandSaveTitle
        )
    }

    suspend fun saveParsedResponseToDatabase(
        sessionId: Long,
        parsed: ParsedLlmResponse,
        targetLang: String
    ) = withContext(Dispatchers.IO) {
        // Save assistant message to Room
        val message = Message(
            sessionId = sessionId,
            role = "assistant",
            text = parsed.cleanReply,
            translation = parsed.translation,
            phonetic = parsed.phonetic
        )
        messageDao.insertMessage(message)

        // Save automatic flashcards to Room
        parsed.flashcards.forEach { card ->
            val existing = flashcardDao.getFlashcardByWord(card.word)
            if (existing == null) {
                flashcardDao.insertFlashcard(
                    Flashcard(
                        word = card.word,
                        phonetic = card.phonetic,
                        definition = card.definition,
                        translation = card.translation,
                        contextSentence = card.context,
                        language = targetLang
                    )
                )
            }
        }

        // Save corrections reports to Room
        parsed.corrections.forEach { corr ->
            reportDao.insertReport(
                CorrectionReport(
                    sessionId = sessionId,
                    originalText = corr.original,
                    correctedText = corr.corrected,
                    explanation = corr.explanation
                )
            )
        }
    }
}
