package com.example.ui.localization

object LocaleStrings {
    interface Dictionary {
        // Tabs
        val tabChat: String
        val tabVocab: String
        val tabReports: String
        val tabSessions: String
        val tabSettings: String

        // ChatScreen
        val chatLab: String
        val ttsStatus: String
        val thinking: String
        val hideTranslation: String
        val tapForTranslation: String
        val listening: String
        val analyzing: String
        val replyIn: String
        val voiceInput: String
        val send: String
        val holdToTalk: String
        val releaseToSend: String
        val slideUpToCancel: String
        val releaseToCancel: String

        // FlashcardsScreen
        val leitnerStudy: String
        val myDictionary: String
        val addWordFab: String
        val addWordTitle: String
        val wordLabel: String
        val translationLabel: String
        val definitionLabel: String
        val exampleLabel: String
        val addBtn: String
        val cancelBtn: String
        val allCaughtUp: String
        val noDueCardsDesc: String
        val dueReview: String
        val revealDefinition: String
        val flipBack: String
        val forgot: String
        val remembered: String
        val noVocabTitle: String
        val noVocabDesc: String

        // ReportsScreen
        val reportsTitle: String
        val competencyTitle: String
        val grammarAccuracy: String
        val fluency: String
        val vocabComplexity: String
        val sentences: String
        val grammarFixes: String
        val grade: String
        val grammarWarning: String
        val listenCorrection: String
        val originalError: String
        val correctedExpression: String
        val tutorExplanation: String
        val grammarPerfectTitle: String
        val grammarPerfectDesc: String

        // SettingsScreen
        val settingsTitle: String
        val activeLlmNode: String
        val activeProvider: String
        val modelIdentifier: String
        val apiKeyManagement: String
        val apiKeyDesc: String
        val geminiApiKey: String
        val openaiApiKey: String
        val openaiBaseUrl: String
        val claudeApiKey: String
        val claudeBaseUrl: String
        val ollamaNode: String
        val ollamaUrl: String
        val fallbackTitle: String
        val fallbackProvider: String
        val fallbackModel: String
        val ttsSettingsTitle: String
        val ttsRate: String
        val ttsPitch: String
        val defaultTranslator: String
        val defaultTranslatorDesc: String
        val saveConfig: String
        val saveSuccess: String
        val uiLanguageLabel: String
        val uiLanguageDesc: String

        // HistoryScreen
        val convLabs: String
        val newSessionTitle: String
        val newSessionDesc: String
        val initSession: String
        val sessionNamePlaceholder: String
        val targetLanguage: String
        val difficultyLevel: String
        val beginBtn: String
        val sessionHistoryLogs: String
        val practicePrefix: String
        val asrEnabled: String
        val ttsEnabled: String
        val defaultAsrDesc: String
        val defaultTtsDesc: String
    }

    private val english = object : Dictionary {
        override val tabChat = "Chat"
        override val tabVocab = "Vocab"
        override val tabReports = "Reports"
        override val tabSessions = "Sessions"
        override val tabSettings = "Settings"

        override val chatLab = "Chat Lab"
        override val ttsStatus = "TTS Status"
        override val thinking = "is thinking..."
        override val hideTranslation = "Hide translation"
        override val tapForTranslation = "Tap for translation"
        override val listening = "Listening to speech..."
        override val analyzing = "Analyzing speech..."
        override val replyIn = "Reply in"
        override val voiceInput = "Voice Input"
        override val send = "Send"
        override val holdToTalk = "Hold to talk, release to send"
        override val releaseToSend = "Release to send"
        override val slideUpToCancel = "Slide up to cancel"
        override val releaseToCancel = "Release to cancel"

        override val leitnerStudy = "Leitner Study"
        override val myDictionary = "My Dictionary"
        override val addWordFab = "Add Word Manually"
        override val addWordTitle = "Add Word to Dictionary"
        override val wordLabel = "Word / Phrase"
        override val translationLabel = "Translation"
        override val definitionLabel = "Definition (Optional)"
        override val exampleLabel = "Example Sentence (Optional)"
        override val addBtn = "Add"
        override val cancelBtn = "Cancel"
        override val allCaughtUp = "All caught up!"
        override val noDueCardsDesc = "No due vocabulary reviews are left for now. Great work! Check back later or chat more with OmniLingua."
        override val dueReview = "Due Review"
        override val revealDefinition = "Tap Card to Reveal Definition"
        override val flipBack = "Tap Card to Flip Back"
        override val forgot = "Forgot"
        override val remembered = "Remembered"
        override val noVocabTitle = "No Vocabulary Generated"
        override val noVocabDesc = "Whenever you chat with OmniLingua, difficult words are automatically identified, translated, and generated as cards here! You can also click '+' to add manually."

        override val reportsTitle = "Grammar & Expression Corrections"
        override val competencyTitle = "Language Competency Analysis"
        override val grammarAccuracy = "Grammar Accuracy"
        override val fluency = "Conversational Fluency"
        override val vocabComplexity = "Vocabulary Complexity"
        override val sentences = "Sentences"
        override val grammarFixes = "Grammar Fixes"
        override val grade = "Grade"
        override val grammarWarning = "Grammar Warning"
        override val listenCorrection = "Listen to correction"
        override val originalError = "Original error"
        override val correctedExpression = "Corrected expression"
        override val tutorExplanation = "Tutor Explanation:"
        override val grammarPerfectTitle = "Your Grammar looks perfect!"
        override val grammarPerfectDesc = "OmniLingua has not detected any grammatical errors in your speech yet. Keep practicing and conversational errors will be analyzed right here!"

        override val settingsTitle = "Developer Keys & Lab Config"
        override val activeLlmNode = "Active LLM Node"
        override val activeProvider = "Active Provider"
        override val modelIdentifier = "Model Identifier"
        override val apiKeyManagement = "API Key Management"
        override val apiKeyDesc = "Keys are saved securely on this local device only. Leaving Google key blank defaults to AI Studio Secrets."
        override val geminiApiKey = "Gemini API Key"
        override val openaiApiKey = "OpenAI API Key"
        override val openaiBaseUrl = "OpenAI Base URL"
        override val claudeApiKey = "Claude API Key"
        override val claudeBaseUrl = "Claude Base URL"
        override val ollamaNode = "Ollama Local Node"
        override val ollamaUrl = "Ollama Endpoint Base URL"
        override val fallbackTitle = "High-Availability Fallback Node"
        override val fallbackProvider = "Fallback Provider"
        override val fallbackModel = "Fallback Model Identifier"
        override val ttsSettingsTitle = "Speech Synthesis (TTS) & UI Settings"
        override val ttsRate = "TTS Speech Rate"
        override val ttsPitch = "TTS Pitch Tone"
        override val defaultTranslator = "Default Translator assistance"
        override val defaultTranslatorDesc = "Always displays mother tongue translations immediately beneath replies."
        override val saveConfig = "Save Config"
        override val saveSuccess = "Configurations saved successfully!"
        override val uiLanguageLabel = "UI Language"
        override val uiLanguageDesc = "Select the language for the application user interface."

        override val convLabs = "Conversational Labs"
        override val newSessionTitle = "New Language Lab Session"
        override val newSessionDesc = "Customize targets, difficulties, and practice!"
        override val initSession = "Initialize Session"
        override val sessionNamePlaceholder = "Session Name (e.g. Cafe Ordering)"
        override val targetLanguage = "Target Language"
        override val difficultyLevel = "Difficulty Level"
        override val beginBtn = "Begin Lab Dialogue"
        override val sessionHistoryLogs = "Session History logs"
        override val practicePrefix = "Practice"
        override val asrEnabled = "Enable ASR Model"
        override val ttsEnabled = "Enable TTS Model"
        override val defaultAsrDesc = "Disabled will use system's built-in speech recognition."
        override val defaultTtsDesc = "Disabled will use system's built-in text to speech."
    }

    private val chinese = object : Dictionary {
        override val tabChat = "聊天"
        override val tabVocab = "词汇"
        override val tabReports = "报告"
        override val tabSessions = "会话"
        override val tabSettings = "设置"

        override val chatLab = "聊天实验室"
        override val ttsStatus = "语音合成状态"
        override val thinking = "正在思考..."
        override val hideTranslation = "隐藏翻译"
        override val tapForTranslation = "点击翻译"
        override val listening = "正在聆听语音..."
        override val analyzing = "正在分析语音..."
        override val replyIn = "用"
        override val voiceInput = "语音输入"
        override val send = "发送"
        override val holdToTalk = "按住说话，松开发送"
        override val releaseToSend = "松开发送"
        override val slideUpToCancel = "上滑取消"
        override val releaseToCancel = "松开取消"

        override val leitnerStudy = "莱特纳学习"
        override val myDictionary = "我的词典"
        override val addWordFab = "手动添加单词"
        override val addWordTitle = "添加单词到词典"
        override val wordLabel = "单词 / 短语"
        override val translationLabel = "翻译"
        override val definitionLabel = "定义 (可选)"
        override val exampleLabel = "例句 (可选)"
        override val addBtn = "添加"
        override val cancelBtn = "取消"
        override val allCaughtUp = "全复习完了！"
        override val noDueCardsDesc = "目前没有需要复习的词汇。做得好！稍后再来看或与 OmniLingua 进行更多对话吧。"
        override val dueReview = "待复习"
        override val revealDefinition = "点击卡片显示定义"
        override val flipBack = "点击卡片翻回正面"
        override val forgot = "忘记"
        override val remembered = "记得"
        override val noVocabTitle = "尚未生成词汇"
        override val noVocabDesc = "每当您与 OmniLingua 对话时，难词都会被自动识别、翻译并在此生成卡片！您也可以点击 '+' 手动添加。"

        override val reportsTitle = "语法与表达纠错"
        override val competencyTitle = "语言能力分析"
        override val grammarAccuracy = "语法准确度"
        override val fluency = "会话流畅度"
        override val vocabComplexity = "词汇复杂度"
        override val sentences = "句子数"
        override val grammarFixes = "语法纠正数"
        override val grade = "等级"
        override val grammarWarning = "语法警告"
        override val listenCorrection = "听取纠正"
        override val originalError = "原始错误"
        override val correctedExpression = "纠正后的表达"
        override val tutorExplanation = "导师解释："
        override val grammarPerfectTitle = "您的语法看起来很完美！"
        override val grammarPerfectDesc = "OmniLingua 尚未在您的发言中检测到任何语法错误。继续练习，对话中的错误将在此被分析！"

        override val settingsTitle = "开发者密钥与实验室配置"
        override val activeLlmNode = "活动大模型节点"
        override val activeProvider = "活动服务商"
        override val modelIdentifier = "模型标识符"
        override val apiKeyManagement = "API 密钥管理"
        override val apiKeyDesc = "密钥仅安全地保存在本地设备上。留空 Google 密钥将默认使用 AI Studio Secrets。"
        override val geminiApiKey = "Gemini API 密钥"
        override val openaiApiKey = "OpenAI API 密钥"
        override val openaiBaseUrl = "OpenAI 基础 URL"
        override val claudeApiKey = "Claude API 密钥"
        override val claudeBaseUrl = "Claude 基础 URL"
        override val ollamaNode = "Ollama 本地节点"
        override val ollamaUrl = "Ollama 终端基础 URL"
        override val fallbackTitle = "高可用备用节点"
        override val fallbackProvider = "备用服务商"
        override val fallbackModel = "备用模型标识符"
        override val ttsSettingsTitle = "语音合成 (TTS) 与 UI 设置"
        override val ttsRate = "TTS 语速"
        override val ttsPitch = "TTS 音调"
        override val defaultTranslator = "默认翻译助手"
        override val defaultTranslatorDesc = "始终在回复下方立即显示母语翻译。"
        override val saveConfig = "保存配置"
        override val saveSuccess = "配置保存成功！"
        override val uiLanguageLabel = "UI 语言"
        override val uiLanguageDesc = "选择应用程序界面的语言。"

        override val convLabs = "对话实验室"
        override val newSessionTitle = "新建语言实验室会话"
        override val newSessionDesc = "自定义目标、难度并进行练习！"
        override val initSession = "初始化会话"
        override val sessionNamePlaceholder = "会话名称 (例如：咖啡店点餐)"
        override val targetLanguage = "目标语言"
        override val difficultyLevel = "难度等级"
        override val beginBtn = "开始实验室对话"
        override val sessionHistoryLogs = "会话历史记录"
        override val practicePrefix = "练习"
        override val asrEnabled = "启用语音识别模型"
        override val ttsEnabled = "启用TTS模型"
        override val defaultAsrDesc = "关闭使用系统自带语音识别"
        override val defaultTtsDesc = "关闭使用系统自带TTS"
    }

    fun get(lang: String): Dictionary {
        return if (lang.equals("zh", ignoreCase = true)) chinese else english
    }
}
