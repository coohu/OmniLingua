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
import kotlinx.coroutines.Job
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
        reportDao = database.reportDao(),
        modelInfoDao = database.modelInfoDao()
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

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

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
            onSttStateChanged = { state -> _sttState.value = state },
            onAudioLevelChanged = { level -> _audioLevel.value = level },
            recognitionService = repository.recognitionService,
            synthesisService = repository.synthesisService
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

    private fun mapRawErrorToFriendlyMessage(rawError: String, uiLang: String): String {
        val lang = uiLang.lowercase()
        val errorLower = rawError.lowercase()

        return when {
            // Missing API Key cases
            errorLower.contains("missing api key") ||
            errorLower.contains("not set") ||
            errorLower.contains("is not set") ||
            errorLower.contains("blank") -> {
                when (lang) {
                    "zh" -> "未检测到 API Key。请前往“设置”页面配置 API Key，或在 AI Studio 的 Secrets 面板中添加。"
                    "ja" -> "APIキーが設定されていません。設定画面でAPIキーを入力してください。"
                    "fr" -> "Clé API manquante. Veuillez configurer votre clé API dans les Paramètres."
                    "es" -> "Falta la clave API. Configure su clave API en la página de Ajustes."
                    "de" -> "API-Schlüssel fehlt. Bitte konfigurieren Sie Ihren API-Schlüssel in den Einstellungen."
                    else -> "API Key is missing. Please configure your API Key in the Settings page or Secrets panel."
                }
            }

            // Quota / Billing / Insufficient funds / Out of credits (费用不足 / 提醒充值)
            errorLower.contains("insufficient_quota") ||
            errorLower.contains("insufficient funds") ||
            errorLower.contains("insufficient_funds") ||
            errorLower.contains("credit_balance_too_low") ||
            errorLower.contains("exceeded your current quota") ||
            errorLower.contains("quota_exceeded") ||
            errorLower.contains("out of credits") ||
            errorLower.contains("billing") ||
            errorLower.contains("402") ||
            errorLower.contains("payment_required") ||
            errorLower.contains("account_deactivated") ||
            errorLower.contains("resource_exhausted") -> {
                when (lang) {
                    "zh" -> "账户余额不足或配额已耗尽（费用不足/超额）。请前往对应 AI 服务商平台进行充值，或在“设置”页面切换至其他可用大模型节点。"
                    "ja" -> "アカウントの残高またはクォータが不足しています（費用不足）。サービスプロバイダーでチャージするか、設定で別のノードに切り替えてください。"
                    "fr" -> "Solde ou quota insuffisant. Veuillez recharger votre compte sur la plateforme du fournisseur ou changer de nœud dans les Paramètres."
                    "es" -> "Saldo o cuota insuficiente. Por favor recargue su cuenta en la plataforma del proveedor o cambie de nodo en Ajustes."
                    "de" -> "Guthaben oder Quote unzureichend. Bitte laden Sie Ihr Konto beim Anbieter auf oder wechseln Sie den Knoten in den Einstellungen."
                    else -> "Account balance or API quota exhausted. Please top up your account on the provider platform, or switch to another model node in Settings."
                }
            }

            // Auth / Invalid key / 401
            errorLower.contains("401") ||
            errorLower.contains("unauthorized") ||
            errorLower.contains("auth") ||
            errorLower.contains("invalid_api_key") ||
            errorLower.contains("invalid key") ||
            errorLower.contains("key is invalid") ||
            errorLower.contains("incorrect api key") ||
            errorLower.contains("api key is invalid") -> {
                when (lang) {
                    "zh" -> "API 身份验证失败（HTTP 401）。请前往“设置”页面检查并修改对应的 API Key 或 API 接入点是否正确。"
                    "ja" -> "API認証に失敗しました（HTTP 401）。設定画面でAPIキーおよびAPIエンドポイントを確認・修正してください。"
                    "fr" -> "Échec de l'authentification API (HTTP 401). Veuillez vérifier et corriger votre clé API ou votre URL dans les Paramètres."
                    "es" -> "Error de autenticación API (HTTP 401). Por favor verifique y corrija su clave API o URL en la página de Ajustes."
                    "de" -> "API-Authentifizierung fehlgeschlagen (HTTP 401). Bitte überprüfen und korrigieren Sie Ihren API-Schlüssel in den Einstellungen."
                    else -> "API authentication failed (HTTP 401). Please check and update your API Key or endpoint in the Settings page."
                }
            }

            // 404 Not Found / Model or Base URL Error
            errorLower.contains("404") ||
            errorLower.contains("not found") ||
            errorLower.contains("model_not_found") ||
            errorLower.contains("does not exist") ||
            errorLower.contains("unknown model") ||
            errorLower.contains("no such model") -> {
                when (lang) {
                    "zh" -> "未找到请求的 API 端点或模型（HTTP 404）。请前往“设置”页面检查并修改 Base URL 或 Model ID（模型 ID）。"
                    "ja" -> "リクエストされたAPIエンドポイントまたはモデルが見つかりません（HTTP 404）。設定画面でBase URLおよびモデルIDを確認・修正してください。"
                    "fr" -> "Ressource ou modèle non trouvé (HTTP 404). Veuillez vérifier le Base URL et l'ID du Modèle dans les Paramètres."
                    "es" -> "Modelo o endpoint no encontrado (HTTP 404). Por favor verifique la URL Base o el ID del Modelo en la página de Ajustes."
                    "de" -> "Ressource oder Modell nicht gefunden (HTTP 404). Bitte überprüfen Sie die Basis-URL und die Modell-ID in den Einstellungen."
                    else -> "Requested resource or model was not found (HTTP 404). Please check and modify your Base URL or Model ID in the Settings page."
                }
            }

            // Rate Limit cases / 429
            errorLower.contains("rate_limit") ||
            errorLower.contains("429") ||
            errorLower.contains("too many requests") ||
            errorLower.contains("limit exceeded") -> {
                when (lang) {
                    "zh" -> "请求过于频繁或超出速率限制（HTTP 429）。请稍后再试，或前往“设置”页面切换至备用大模型节点。"
                    "ja" -> "リクエストが多すぎるか制限を超過しました（HTTP 429）。少し待ってから再試行するか、設定で別のノードに切り替えてください。"
                    "fr" -> "Trop de requêtes ou limite de vitesse dépassée (HTTP 429). Veuillez patienter ou changer de nœud dans les Paramètres."
                    "es" -> "Demasiadas solicitudes o límite alcanzado (HTTP 429). Espere un momento o cambie de nodo en Ajustes."
                    "de" -> "Zu viele Anfragen oder Ratenlimit überschritten (HTTP 429). Bitte warten Sie oder wechseln Sie den Knoten in den Einstellungen."
                    else -> "Rate limit exceeded or too many requests (HTTP 429). Please wait a moment before retrying, or switch to a fallback node in Settings."
                }
            }

            // Connection / Timeout cases
            errorLower.contains("timeout") ||
            errorLower.contains("connect") ||
            errorLower.contains("host") ||
            errorLower.contains("resolv") ||
            errorLower.contains("socket") ||
            errorLower.contains("connection error") ||
            errorLower.contains("network connection timeout") -> {
                when (lang) {
                    "zh" -> "网络连接超时或解析失败。请确保设备网络连接正常，或前往“设置”页面核对 Base URL。"
                    "ja" -> "ネットワーク接続タイムアウトまたはエラーが発生しました。接続およびBase URLを確認してください。"
                    "fr" -> "Délai de connexion réseau dépassé. Veuillez vérifier votre connexion Internet ou l'URL de base dans les Paramètres."
                    "es" -> "Tiempo de conexión agotado. Por favor verifique su conexión a Internet o la URL Base en Ajustes."
                    "de" -> "Zeitüberschreitung der Netzwerkverbindung. Bitte überprüfen Sie Ihre Internetverbindung oder die Basis-URL in den Einstellungen."
                    else -> "Network connection timeout or failed. Please check your internet connection or verify the Base URL in Settings."
                }
            }

            // Generic HTTP Bad Request / 400
            errorLower.contains("400") || errorLower.contains("bad request") -> {
                when (lang) {
                    "zh" -> "请求格式或参数错误（HTTP 400）。当前模型可能不支持该参数，请尝试前往“设置”页面更换模型或修改配置。"
                    "ja" -> "無効なリクエストです（HTTP 400）。選択したモデルがパラメータをサポートしていない可能性があります。設定でモデルを変更してください。"
                    "fr" -> "Format de requête invalide (HTTP 400). Le modèle sélectionné peut ne pas prendre en charge ces paramètres."
                    "es" -> "Petición incorrecta (HTTP 400). Es posible que el modelo seleccionado no admita estos parámetros."
                    "de" -> "Ungültige Anfrage (HTTP 400). Das ausgewählte Modell unterstützt diese Parameter möglicherweise nicht."
                    else -> "Bad Request (HTTP 400). The selected model may not support current request parameters, please check settings or try another model."
                }
            }

            // 500 / 502 / 503 / 504 Server Error
            errorLower.contains("500") || errorLower.contains("502") || errorLower.contains("503") || errorLower.contains("504") || errorLower.contains("server error") -> {
                when (lang) {
                    "zh" -> "远程 AI 服务商服务器内部错误（HTTP 5xx）。服务商暂时不可用，请稍后再试或在“设置”中切换至备用节点。"
                    "ja" -> "サーバー内部エラーが発生しました（HTTP 5xx）。プロバイダーが一時的に利用できません。時間をおいて試すか別ノードに切り替えてください。"
                    "fr" -> "Erreur interne du serveur distant (HTTP 5xx). Le service est temporairement indisponible."
                    "es" -> "Error interno del servidor remoto (HTTP 5xx). El servicio no está disponible temporalmente."
                    "de" -> "Interner Serverfehler des Anbieters (HTTP 5xx). Der Dienst ist vorübergehend nicht verfügbar."
                    else -> "Remote server internal error (HTTP 5xx). The provider is temporarily unavailable, please try again later or switch to a fallback node in Settings."
                }
            }

            else -> {
                when (lang) {
                    "zh" -> "大模型节点调用失败，请检查“设置”页面配置。错误详情: $rawError"
                    "ja" -> "LLMノードの呼び出しに失敗しました。設定を確認してください。詳細: $rawError"
                    "fr" -> "Échec de l'appel au nœud LLM. Veuillez vérifier les paramètres. Détail : $rawError"
                    "es" -> "Error al llamar al nodo LLM. Verifique los ajustes. Detalle: $rawError"
                    "de" -> "Aufruf des LLM-Knotens fehlgeschlagen. Bitte Einstellungen prüfen. Details: $rawError"
                    else -> "LLM Node call failed, please check Settings. Detail: $rawError"
                }
            }
        }
    }

    private var activeSessionMessagesJob: Job? = null
    private var activeSessionReportsJob: Job? = null

    fun setActiveSession(sessionId: Long) {
        _activeSessionId.value = sessionId
        _expandedMessageIds.value = emptySet()
        
        activeSessionMessagesJob?.cancel()
        activeSessionReportsJob?.cancel()

        activeSessionMessagesJob = viewModelScope.launch {
            // Find active session
            val session = database.sessionDao().getSessionById(sessionId)
            _activeSession.value = session
            session?.targetLanguage?.let { lang ->
                repository.recognitionService.targetLanguage = lang
            }
            // Load session messages
            repository.getMessagesForSession(sessionId).collect { msgList ->
                _messages.value = msgList
            }
        }

        activeSessionReportsJob = viewModelScope.launch {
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
                activeSessionMessagesJob?.cancel()
                activeSessionReportsJob?.cancel()
                activeSessionMessagesJob = null
                activeSessionReportsJob = null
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
                _errorMessage.value = mapRawErrorToFriendlyMessage(result.error, _uiLanguage.value)
            }

            // 4. Parse the LLM response metadata (CUI actions, translations, corrections, flashcards)
            val parsed = repository.parseResponse(result.replyText)

            // 5. Check and run CUI controls on the fly!
            val currentSession = database.sessionDao().getSessionById(sessionId)
            var actualLanguage = currentSession?.targetLanguage ?: _activeSession.value?.targetLanguage ?: "English"
            var actualDifficulty = currentSession?.difficultyLevel ?: _activeSession.value?.difficultyLevel ?: "Beginner"
            var cuiAnnounced = false
            var announcementParts = mutableListOf<String>()
            val targetCmdLang = parsed.commandLanguage ?: detectLanguageFromUserIntent(userText)

            if (targetCmdLang != null && targetCmdLang != actualLanguage) {
                actualLanguage = targetCmdLang
                repository.recognitionService.targetLanguage = actualLanguage
                val annMsg = if (_uiLanguage.value.equals("zh", ignoreCase = true)) {
                    "🌐 切换练习语言到${actualLanguage}成功"
                } else {
                    "🌐 Switch practice language to $actualLanguage successful"
                }
                announcementParts.add(annMsg)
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
                database.sessionDao().getSessionById(sessionId)?.let { session ->
                    val updated = session.copy(title = parsed.commandSaveTitle)
                    database.sessionDao().insertSession(updated)
                    if (_activeSessionId.value == sessionId) {
                        _activeSession.value = updated
                    }
                }
            }

            // If CUI command triggered, apply session metadata adjustments and build updated system instruction
            if (cuiAnnounced) {
                repository.recognitionService.targetLanguage = actualLanguage
                repository.updateSessionPrompt(sessionId, actualLanguage, actualDifficulty)
                _cuiAnnouncement.value = announcementParts.joinToString("\n")
                // Re-sync session state
                val reSynced = database.sessionDao().getSessionById(sessionId)
                if (_activeSessionId.value == sessionId) {
                    _activeSession.value = reSynced
                }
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
        speechManager?.startListening(language, preferences.asrSwitch)
    }

    fun stopListening() {
        speechManager?.stopListening()
    }

    fun cancelListening() {
        speechManager?.cancelListening()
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

    private fun detectLanguageFromUserIntent(text: String): String? {
        val lower = text.lowercase()
        val containsSwitchKeyword = lower.contains("练习") || lower.contains("切换") || lower.contains("想学") ||
                lower.contains("switch") || lower.contains("practice") || lower.contains("change to") || lower.contains("learn")
        if (!containsSwitchKeyword) return null
        return when {
            lower.contains("日语") || lower.contains("japanese") || lower.contains("日文") || lower.contains("日本语") -> "Japanese"
            lower.contains("英语") || lower.contains("english") || lower.contains("英文") -> "English"
            lower.contains("法语") || lower.contains("french") || lower.contains("法文") -> "French"
            lower.contains("西班牙语") || lower.contains("spanish") || lower.contains("西班牙文") -> "Spanish"
            lower.contains("德语") || lower.contains("german") || lower.contains("德文") -> "German"
            lower.contains("中文") || lower.contains("chinese") || lower.contains("普通话") -> "Chinese"
            lower.contains("韩语") || lower.contains("korean") || lower.contains("韩文") || lower.contains("韩国语") -> "Korean"
            lower.contains("俄语") || lower.contains("russian") || lower.contains("俄文") -> "Russian"
            lower.contains("意大利语") || lower.contains("italian") || lower.contains("意大利文") -> "Italian"
            else -> null
        }
    }
    fun getModelsForBaseUrl(baseUrl: String): Flow<List<ModelInfo>> {
        return repository.getModelsForBaseUrl(baseUrl)
    }

    fun fetchModelsForBaseUrl(baseUrl: String, apiKey: String = "", provider: String = "", onResult: ((Int) -> Unit)? = null) {
        viewModelScope.launch {
            val list = repository.fetchAndCacheModels(baseUrl, apiKey, provider)
            onResult?.invoke(list.size)
        }
    }
    override fun onCleared() {
        super.onCleared()
        speechManager?.destroy()
    }
}
