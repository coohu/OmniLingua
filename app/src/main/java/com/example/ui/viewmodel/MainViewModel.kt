package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.*
import com.example.data.pref.AppPreferences
import com.example.data.repository.LanguageRepository
import com.example.data.repository.LlmResult
import com.example.ui.speech.SpeechManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppScreen {
    CHAT, FLASHCARDS, REPORTS, SETTINGS, SESSION_HISTORY
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    val preferences = AppPreferences(application)

    private val repository = LanguageRepository(
        context = application,
        sessionDao = database.sessionDao(),
        messageDao = database.messageDao(),
        flashcardDao = database.flashcardDao(),
        reportDao = database.reportDao()
    )

    // Speech Managers (TTS / STT)
    private var speechManager: SpeechManager? = null

    // UI States
    private val _currentScreen = MutableStateFlow(AppScreen.CHAT)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    private val _activeSession = MutableStateFlow<Session?>(null)
    val activeSession: StateFlow<Session?> = _activeSession.asStateFlow()

    // Observable states
    val sessions: StateFlow<List<Session>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val flashcards: StateFlow<List<Flashcard>> = repository.allFlashcards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<CorrectionReport>> = repository.allReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Message list of active session
    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    // Reports list of active session
    private val _sessionReports = MutableStateFlow<List<CorrectionReport>>(emptyList())
    val sessionReports: StateFlow<List<CorrectionReport>> = _sessionReports.asStateFlow()

    // LLM Call Status
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // TTS Status
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    // STT Status
    private val _sttState = MutableStateFlow(SpeechManager.SttState.IDLE)
    val sttState: StateFlow<SpeechManager.SttState> = _sttState.asStateFlow()

    // CUI system prompt change announcement Toast trigger state
    private val _cuiAnnouncement = MutableStateFlow<String?>(null)
    val cuiAnnouncement: StateFlow<String?> = _cuiAnnouncement.asStateFlow()

    // Toggle states for showing translation/hints per message ID
    private val _expandedMessageIds = MutableStateFlow<Set<Long>>(emptySet())
    val expandedMessageIds: StateFlow<Set<Long>> = _expandedMessageIds.asStateFlow()

    // UI Language StateFlow
    private val _uiLanguage = MutableStateFlow(preferences.uiLanguage)
    val uiLanguage: StateFlow<String> = _uiLanguage.asStateFlow()

    fun setUiLanguage(lang: String) {
        preferences.uiLanguage = lang
        _uiLanguage.value = lang
    }

    init {
        // Initialize Speech Manager
        speechManager = SpeechManager(
            context = application,
            onTtsSpeakingStarted = { _isSpeaking.value = true },
            onTtsSpeakingFinished = { _isSpeaking.value = false },
            onSttSpeechRecognized = { recognizedText ->
                viewModelScope.launch {
                    sendMessage(recognizedText)
                }
            },
            onSttStateChanged = { state -> _sttState.value = state }
        )

        // Load the most recent session or create a default one
        viewModelScope.launch {
            sessions.collect { sessionList ->
                if (_activeSessionId.value == null) {
                    if (sessionList.isNotEmpty()) {
                        setActiveSession(sessionList.first().id)
                    } else {
                        // Create a default session to make onboarding zero-config
                        val newId = repository.createSession(
                            title = "Daily English Chat",
                            language = "English",
                            difficulty = "Beginner"
                        )
                        setActiveSession(newId)
                    }
                }
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun clearCuiAnnouncement() {
        _cuiAnnouncement.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun setActiveSession(sessionId: Long) {
        _activeSessionId.value = sessionId
        _expandedMessageIds.value = emptySet()
        
        viewModelScope.launch {
            // Find active session
            val session = database.sessionDao().getSessionById(sessionId)
            _activeSession.value = session

            // Load session messages
            repository.getMessagesForSession(sessionId).collect { msgList ->
                _messages.value = msgList
            }
        }

        viewModelScope.launch {
            // Load session report cards
            repository.getReportsForSession(sessionId).collect { repList ->
                _sessionReports.value = repList
            }
        }
    }

    fun createNewSession(title: String, language: String, difficulty: String) {
        viewModelScope.launch {
            val newId = repository.createSession(title, language, difficulty)
            setActiveSession(newId)
            _currentScreen.value = AppScreen.CHAT
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
                _activeSession.value = null
                _messages.value = emptyList()
                _sessionReports.value = emptyList()
            }
        }
    }

    // --- Core Conversation Logic ---

    fun sendMessage(userText: String) {
        val sessionId = _activeSessionId.value ?: return
        if (userText.trim().isEmpty()) return

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            // 1. Save user's message to local database immediately
            val userMsgId = repository.addMessage(
                Message(
                    sessionId = sessionId,
                    role = "user",
                    text = userText
                )
            )

            // 2. Fetch dialog history for LLM context
            val currentHistory = _messages.value.takeLast(10) // Context window: last 10 messages

            // 3. Send to Repository (supports multi-provider and fallback routing!)
            val result: LlmResult = try {
                repository.sendMessageToLlm(sessionId, userText, currentHistory)
            } catch (e: Exception) {
                LlmResult(
                    replyText = "Connection error. Please check settings.",
                    finalProvider = preferences.currentProvider,
                    fallbackTriggered = false,
                    rawResponse = "",
                    error = e.message
                )
            }

            if (result.error != null) {
                _errorMessage.value = "Node failed: ${result.error}"
            }

            // 4. Parse the LLM response metadata (CUI actions, translations, corrections, flashcards)
            val parsed = repository.parseResponse(result.replyText)

            // 5. Check and run CUI controls on the fly!
            var actualLanguage = _activeSession.value?.targetLanguage ?: "English"
            var actualDifficulty = _activeSession.value?.difficultyLevel ?: "Beginner"
            var cuiAnnounced = false
            var announcementParts = mutableListOf<String>()

            if (parsed.commandLanguage != null && parsed.commandLanguage != actualLanguage) {
                actualLanguage = parsed.commandLanguage
                announcementParts.add("🌐 Language switched to $actualLanguage")
                cuiAnnounced = true
            }

            if (parsed.commandDifficulty != null && parsed.commandDifficulty != actualDifficulty) {
                actualDifficulty = parsed.commandDifficulty
                announcementParts.add("⚡ Difficulty adjusted to $actualDifficulty")
                cuiAnnounced = true
            }

            if (parsed.commandSaveTitle != null) {
                announcementParts.add("💾 Session saved as '${parsed.commandSaveTitle}'")
                cuiAnnounced = true
                // Update session title in Room
                _activeSession.value?.let { session ->
                    val updated = session.copy(title = parsed.commandSaveTitle)
                    database.sessionDao().insertSession(updated)
                }
            }

            // If CUI command triggered, apply session metadata adjustments and build updated system instruction
            if (cuiAnnounced) {
                repository.updateSessionPrompt(sessionId, actualLanguage, actualDifficulty)
                _cuiAnnouncement.value = announcementParts.joinToString("\n")
                // Re-sync session state
                _activeSession.value = database.sessionDao().getSessionById(sessionId)
            }

            // 6. Save final assistant response, generated flashcards, and grammar errors to Room
            repository.saveParsedResponseToDatabase(sessionId, parsed, actualLanguage)

            // 7. TTS play clean response automatically (if enabled or standard)
            speakTts(parsed.cleanReply, actualLanguage)

            _isLoading.value = false
        }
    }

    // --- Speech TTS Controllers ---

    fun speakTts(text: String, language: String) {
        speechManager?.speak(
            text = text,
            languageName = language,
            speed = preferences.ttsSpeed,
            pitch = preferences.ttsPitch
        )
    }

    fun stopSpeaking() {
        speechManager?.stopSpeaking()
        _isSpeaking.value = false
    }

    // --- Speech STT Controllers ---

    fun startListening() {
        stopSpeaking()
        val language = _activeSession.value?.targetLanguage ?: "English"
        speechManager?.startListening(language)
    }

    fun stopListening() {
        speechManager?.stopListening()
    }

    // --- Bubble Helper Toggles ---

    fun toggleTranslation(messageId: Long) {
        val current = _expandedMessageIds.value.toMutableSet()
        if (current.contains(messageId)) {
            current.remove(messageId)
        } else {
            current.add(messageId)
        }
        _expandedMessageIds.value = current
    }

    // --- Flashcards / Leitner Box Persistence Actions ---

    fun addManualFlashcard(word: String, definition: String, translation: String, contextSentence: String) {
        val lang = _activeSession.value?.targetLanguage ?: "English"
        viewModelScope.launch {
            repository.addFlashcard(
                Flashcard(
                    word = word,
                    definition = definition,
                    translation = translation,
                    contextSentence = contextSentence,
                    language = lang
                )
            )
        }
    }

    fun deleteFlashcard(id: Long) {
        viewModelScope.launch {
            repository.deleteFlashcard(id)
        }
    }

    fun markFlashcardResult(card: Flashcard, remembered: Boolean) {
        viewModelScope.launch {
            val newBox = if (remembered) {
                (card.boxNumber + 1).coerceAtMost(5)
            } else {
                1 // Leitner resets to Box 1 on failure!
            }
            // Schedule review intervals: Box 1: 1 min, Box 2: 10 mins, Box 3: 1 hour, Box 4: 1 day, Box 5: 1 week
            val intervalMs = when (newBox) {
                1 -> 60_000L
                2 -> 600_000L
                3 -> 3600_000L
                4 -> 86400_000L
                5 -> 7 * 86400_000L
                else -> 60_000L
            }
            val updated = card.copy(
                boxNumber = newBox,
                nextReviewTime = System.currentTimeMillis() + intervalMs,
                mastered = newBox == 5
            )
            repository.addFlashcard(updated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager?.destroy()
    }
}
