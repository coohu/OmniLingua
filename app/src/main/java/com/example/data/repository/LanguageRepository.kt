package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.api.*
import com.example.data.db.*
import com.example.data.pref.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.Response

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
    private val reportDao: ReportDao
) {
    private val prefs = AppPreferences(context)

    // Room DB getters
    val allSessions: Flow<List<Session>> = sessionDao.getAllSessions()
    val allFlashcards: Flow<List<Flashcard>> = flashcardDao.getAllFlashcards()
    val allReports: Flow<List<CorrectionReport>> = reportDao.getAllReports()

    fun getMessagesForSession(sessionId: Long): Flow<List<Message>> = messageDao.getMessagesForSession(sessionId)
    fun getReportsForSession(sessionId: Long): Flow<List<CorrectionReport>> = reportDao.getReportsForSession(sessionId)

    // Database Actions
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
            You are OmniLingua, an advanced AI Language Tutor. Your role is to help the user practice their target language ($language) at $difficulty level.
            Converse in a natural, friendly, and helpful manner. Keep your responses brief and conversational (max 2-3 sentences), mimicking a real chat partner.
            Always use standard vocabulary suitable for $difficulty level.

            At the very end of your response, you MUST append a parsing metadata section separated by a line with exactly "---":
            ---
            [Translation]: Your reply translated to user's native language (Chinese/English).
            [Phonetic]: IPA phonetic guide or spelling tip for key words in your reply.
            [Corrections]: (Optional) If the user's previous message had grammatical, spelling, or phrasing mistakes, point them out gently here. Format: "Incorrect phrase" -> "Correct phrase" (Explanation).
            [Flashcard]: (Optional) Identify 1-2 useful new vocabulary words from this exchange. Format: "word | definition | translation | example sentence".

            Additionally, you support CUI (Conversational User Interface) commands. If the user explicitly asks to change language, difficulty, or save/exit, output one of these commands on a separate line below "---":
            [COMMAND_SWITCH_LANGUAGE: TargetLanguage] (e.g., Japanese, English, French, Spanish)
            [COMMAND_ADJUST_DIFFICULTY: Level] (e.g., Beginner, Intermediate, Advanced)
            [COMMAND_SAVE_SESSION: SessionTitle]
        """.trimIndent()
    }

    // --- Core Chat / LLM Service ---

    suspend fun sendMessageToLlm(
        sessionId: Long,
        userMessage: String,
        history: List<Message>
    ): LlmResult = withContext(Dispatchers.IO) {
        val session = sessionDao.getSessionById(sessionId) ?: throw IllegalArgumentException("Session not found")
        
        // 1. Determine active provider & models
        val provider = prefs.currentProvider
        val model = prefs.currentModel
        
        Log.d("OmniLingua", "Sending message using primary: $provider with model: $model")

        // 2. Attempt call with primary provider
        val result = try {
            executeLlmCall(provider, model, session.systemPrompt, history, userMessage)
        } catch (e: Exception) {
            Log.e("OmniLingua", "Primary provider $provider failed: ${e.message}", e)
            null
        }

        // 3. Fallback logic
        if (result == null || result.isError) {
            val fallbackProvider = prefs.fallbackProvider
            val fallbackModel = prefs.fallbackModel

            if (fallbackProvider != "none" && fallbackProvider != provider) {
                Log.d("OmniLingua", "Triggering Fallback: $fallbackProvider with model: $fallbackModel")
                try {
                    val fallbackResult = executeLlmCall(fallbackProvider, fallbackModel, session.systemPrompt, history, userMessage)
                    if (!fallbackResult.isError) {
                        return@withContext LlmResult(
                            replyText = fallbackResult.text,
                            finalProvider = fallbackProvider,
                            fallbackTriggered = true,
                            rawResponse = fallbackResult.text
                        )
                    }
                } catch (e: Exception) {
                    Log.e("OmniLingua", "Fallback provider $fallbackProvider failed too: ${e.message}", e)
                }
            }
            
            // Both failed, return the primary error or a general failure
            return@withContext LlmResult(
                replyText = "Error: Failed to connect to any language learning model nodes. Please check your API keys and internet connection in Settings.",
                finalProvider = provider,
                fallbackTriggered = false,
                rawResponse = "",
                error = result?.errorMsg ?: "Network connection timeout"
            )
        }

        // 4. Return success result
        return@withContext LlmResult(
            replyText = result.text,
            finalProvider = provider,
            fallbackTriggered = false,
            rawResponse = result.text
        )
    }

    private data class LlmResponseRaw(
        val text: String,
        val isError: Boolean,
        val errorMsg: String? = null
    )

    private suspend fun executeLlmCall(
        provider: String,
        model: String,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String
    ): LlmResponseRaw {
        return when (provider) {
            "google" -> callGoogleGemini(model, systemInstruction, history, newPrompt)
            "openai" -> callOpenAi(model, systemInstruction, history, newPrompt, prefs.openaiBaseUrl, prefs.openaiApiKey)
            "anthropic" -> callAnthropic(model, systemInstruction, history, newPrompt, prefs.anthropicBaseUrl, prefs.anthropicApiKey)
            "ollama" -> callOpenAi(model, systemInstruction, history, newPrompt, prefs.ollamaBaseUrl, "") // Ollama uses OpenAI format with empty key
            else -> LlmResponseRaw("Unknown provider", true, "Unknown provider configured")
        }
    }

    // --- Provider-Specific API Handlers ---

    private suspend fun callGoogleGemini(
        model: String,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String
    ): LlmResponseRaw {
        val apiKey = prefs.getEffectiveGoogleApiKey()
        if (apiKey.isEmpty()) {
            return LlmResponseRaw("Missing API Key", true, "Google API Key is not set in settings or secrets panel.")
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        
        // Build conversation history
        val contents = mutableListOf<GeminiContent>()
        
        // Add history turns
        history.forEach { msg ->
            val roleName = if (msg.role == "user") "user" else "model"
            contents.add(GeminiContent(role = roleName, parts = listOf(GeminiPart(text = msg.text))))
        }
        // Add new prompt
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
        val errorString = response.errorBody()?.string() ?: "Unknown API error"
        return LlmResponseRaw("Error: $errorString", true, errorString)
    }

    private suspend fun callOpenAi(
        model: String,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String,
        baseUrl: String,
        apiKey: String
    ): LlmResponseRaw {
        val authHeader = if (apiKey.isNotEmpty()) "Bearer $apiKey" else "Bearer ollama"
        val url = if (baseUrl.endsWith("/")) "${baseUrl}chat/completions" else "$baseUrl/chat/completions"

        val messages = mutableListOf<OpenAiMessage>()
        // Add system instruction
        messages.add(OpenAiMessage("system", systemInstruction))
        // Add history
        history.forEach { msg ->
            val roleName = if (msg.role == "user") "user" else "assistant"
            messages.add(OpenAiMessage(roleName, msg.text))
        }
        // Add new prompt
        messages.add(OpenAiMessage("user", newPrompt))

        val request = OpenAiRequest(
            model = model,
            messages = messages,
            temperature = 0.7f
        )

        val response = ApiClient.universalService.generateOpenAiContent(url, authHeader, request)
        if (response.isSuccessful) {
            val body = response.body()
            val text = body?.choices?.firstOrNull()?.message?.content
            if (text != null) {
                return LlmResponseRaw(text, false)
            }
        }
        val errorString = response.errorBody()?.string() ?: "Unknown OpenAI API error"
        return LlmResponseRaw("Error: $errorString", true, errorString)
    }

    private suspend fun callAnthropic(
        model: String,
        systemInstruction: String,
        history: List<Message>,
        newPrompt: String,
        baseUrl: String,
        apiKey: String
    ): LlmResponseRaw {
        if (apiKey.isEmpty()) {
            return LlmResponseRaw("Missing API Key", true, "Anthropic API Key is not set in settings.")
        }
        val url = if (baseUrl.endsWith("/")) "${baseUrl}v1/messages" else "$baseUrl/v1/messages"

        val messages = mutableListOf<AnthropicMessage>()
        // Add history
        history.forEach { msg ->
            val roleName = if (msg.role == "user") "user" else "assistant"
            messages.add(AnthropicMessage(roleName, msg.text))
        }
        // Add new prompt
        messages.add(AnthropicMessage("user", newPrompt))

        val request = AnthropicRequest(
            model = model,
            system = systemInstruction,
            messages = messages,
            temperature = 0.7f
        )

        val response = ApiClient.universalService.generateAnthropicContent(url, apiKey, request = request)
        if (response.isSuccessful) {
            val body = response.body()
            val text = body?.content?.firstOrNull()?.text
            if (text != null) {
                return LlmResponseRaw(text, false)
            }
        }
        val errorString = response.errorBody()?.string() ?: "Unknown Anthropic API error"
        return LlmResponseRaw("Error: $errorString", true, errorString)
    }

    // --- Parser Engine for Response metadata (Translations, Corrections, Flashcards, Commands) ---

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
                    trimmed.startsWith("[COMMAND_SWITCH_LANGUAGE:") -> {
                        commandLanguage = trimmed.substringAfter("[COMMAND_SWITCH_LANGUAGE:").substringBefore("]").trim()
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
