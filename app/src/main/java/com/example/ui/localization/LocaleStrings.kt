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

    private val japanese = object : Dictionary {
        override val tabChat = "チャット"
        override val tabVocab = "単語帳"
        override val tabReports = "レポート"
        override val tabSessions = "セッション"
        override val tabSettings = "設定"

        override val chatLab = "チャットラボ"
        override val ttsStatus = "音声合成ステータス"
        override val thinking = "考え中..."
        override val hideTranslation = "翻訳を非表示"
        override val tapForTranslation = "タップして翻訳"
        override val listening = "音声を聞き取り中..."
        override val analyzing = "声を分析中..."
        override val replyIn = "返答言語"
        override val voiceInput = "音声入力"
        override val send = "送信"
        override val holdToTalk = "長押しで録音、離して送信"
        override val releaseToSend = "離して送信"
        override val slideUpToCancel = "上にスライドでキャンセル"
        override val releaseToCancel = "離してキャンセル"

        override val leitnerStudy = "ライトナー学習"
        override val myDictionary = "マイ単語帳"
        override val addWordFab = "単語を手動追加"
        override val addWordTitle = "単語帳に追加"
        override val wordLabel = "単語 / フレーズ"
        override val translationLabel = "翻訳"
        override val definitionLabel = "定義 (任意)"
        override val exampleLabel = "例文 (任意)"
        override val addBtn = "追加"
        override val cancelBtn = "キャンセル"
        override val allCaughtUp = "すべて復習完了！"
        override val noDueCardsDesc = "現在復習が必要な単語はありません。素晴らしい！また後で確認するか、OmniLinguaと会話しましょう。"
        override val dueReview = "復習対象"
        override val revealDefinition = "カードをタップして定義を表示"
        override val flipBack = "カードをタップして裏返す"
        override val forgot = "忘れた"
        override val remembered = "覚えてる"
        override val noVocabTitle = "単語がまだ生成されていません"
        override val noVocabDesc = "OmniLinguaとチャットすると、難しい単語が自動的に抽出・翻訳されカードになります！「+」から手動追加も可能です。"

        override val reportsTitle = "文法と表現の添削"
        override val competencyTitle = "言語能力分析"
        override val grammarAccuracy = "文法正確度"
        override val fluency = "会話の流暢さ"
        override val vocabComplexity = "語彙の複雑さ"
        override val sentences = "文の数"
        override val grammarFixes = "文法修正数"
        override val grade = "グレード"
        override val grammarWarning = "文法注意"
        override val listenCorrection = "修正を聞く"
        override val originalError = "元のエラー"
        override val correctedExpression = "修正後の表現"
        override val tutorExplanation = "講師の解説："
        override val grammarPerfectTitle = "文法は完璧です！"
        override val grammarPerfectDesc = "まだ文法エラーは検出されていません。引き続き会話を練習しましょう！"

        override val activeLlmNode = "アクティブLLMノード"
        override val activeProvider = "アクティブプロバイダー"
        override val modelIdentifier = "モデルID"
        override val apiKeyManagement = "APIキー管理"
        override val apiKeyDesc = "キーはこの端末内にのみ安全に保存されます。"
        override val geminiApiKey = "Gemini APIキー"
        override val openaiApiKey = "OpenAI APIキー"
        override val openaiBaseUrl = "OpenAI ベースURL"
        override val claudeApiKey = "Claude APIキー"
        override val claudeBaseUrl = "Claude ベースURL"
        override val ollamaNode = "Ollamaローカルノード"
        override val ollamaUrl = "Ollama エンドポイントURL"
        override val fallbackTitle = "高可用性フォールバックノード"
        override val fallbackProvider = "フォールバックプロバイダー"
        override val fallbackModel = "フォールバックモデルID"
        override val ttsSettingsTitle = "音声合成 (TTS) & UI設定"
        override val ttsRate = "TTS 話速"
        override val ttsPitch = "TTS ピッチ"
        override val defaultTranslator = "デフォルト翻訳アシスト"
        override val defaultTranslatorDesc = "返答の直下に母国語の翻訳を常に表示します。"
        override val saveConfig = "設定を保存"
        override val saveSuccess = "設定が正常に保存されました！"
        override val uiLanguageLabel = "UI 言語"
        override val uiLanguageDesc = "アプリの表示言語を選択します。"

        override val convLabs = "会話ラボ"
        override val newSessionTitle = "新規セッション作成"
        override val newSessionDesc = "目標、難易度をカスタマイズして練習！"
        override val initSession = "セッション初期化"
        override val sessionNamePlaceholder = "セッション名 (例: カフェで注文)"
        override val targetLanguage = "学習対象言語"
        override val difficultyLevel = "難易度"
        override val beginBtn = "対話を開始"
        override val sessionHistoryLogs = "セッション履歴"
        override val practicePrefix = "練習"
        override val asrEnabled = "音声認識モデル有効"
        override val ttsEnabled = "TTSモデル有効"
        override val defaultAsrDesc = "無効時はシステム組み込みの音声認識を使用します。"
        override val defaultTtsDesc = "無効時はシステム組み込みのTTSを使用します。"
    }

    private val french = object : Dictionary {
        override val tabChat = "Discussion"
        override val tabVocab = "Vocabulaire"
        override val tabReports = "Rapports"
        override val tabSessions = "Sessions"
        override val tabSettings = "Paramètres"

        override val chatLab = "Labo de Discussion"
        override val ttsStatus = "Statut TTS"
        override val thinking = "Réfléchit..."
        override val hideTranslation = "Masquer la traduction"
        override val tapForTranslation = "Appuyer pour traduire"
        override val listening = "Écoute en cours..."
        override val analyzing = "Analyse en cours..."
        override val replyIn = "Répondre en"
        override val voiceInput = "Saisie vocale"
        override val send = "Envoyer"
        override val holdToTalk = "Maintenir pour parler, relâcher pour envoyer"
        override val releaseToSend = "Relâcher pour envoyer"
        override val slideUpToCancel = "Glisser vers le haut pour annuler"
        override val releaseToCancel = "Relâcher pour annuler"

        override val leitnerStudy = "Méthode Leitner"
        override val myDictionary = "Mon Dictionnaire"
        override val addWordFab = "Ajouter un mot"
        override val addWordTitle = "Ajouter au dictionnaire"
        override val wordLabel = "Mot / Expression"
        override val translationLabel = "Traduction"
        override val definitionLabel = "Définition (Optionnel)"
        override val exampleLabel = "Exemple (Optionnel)"
        override val addBtn = "Ajouter"
        override val cancelBtn = "Annuler"
        override val allCaughtUp = "Tout est à jour !"
        override val noDueCardsDesc = "Pas de cartes à réviser pour le moment. Beau travail !"
        override val dueReview = "À réviser"
        override val revealDefinition = "Appuyer pour voir la définition"
        override val flipBack = "Appuyer pour retourner la carte"
        override val forgot = "Oublié"
        override val remembered = "Retenu"
        override val noVocabTitle = "Aucun vocabulaire"
        override val noVocabDesc = "En discutant avec OmniLingua, les mots difficiles seront ajoutés ici automatiquement !"

        override val reportsTitle = "Corrections & Grammaire"
        override val competencyTitle = "Analyse des compétences"
        override val grammarAccuracy = "Précision grammaticale"
        override val fluency = "Fluidité"
        override val vocabComplexity = "Complexité du vocabulaire"
        override val sentences = "Phrases"
        override val grammarFixes = "Corrections"
        override val grade = "Niveau"
        override val grammarWarning = "Avertissement"
        override val listenCorrection = "Écouter la correction"
        override val originalError = "Erreur originale"
        override val correctedExpression = "Expression corrigée"
        override val tutorExplanation = "Explication du tuteur :"
        override val grammarPerfectTitle = "Votre grammaire est excellente !"
        override val grammarPerfectDesc = "Aucune erreur détectée pour le moment. Continuez à pratiquer !"

        override val activeLlmNode = "Nœud LLM Actif"
        override val activeProvider = "Fournisseur Actif"
        override val modelIdentifier = "ID du Modèle"
        override val apiKeyManagement = "Gestion des Clés API"
        override val apiKeyDesc = "Les clés sont enregistrées localement et en toute sécurité."
        override val geminiApiKey = "Clé API Gemini"
        override val openaiApiKey = "Clé API OpenAI"
        override val openaiBaseUrl = "URL de base OpenAI"
        override val claudeApiKey = "Clé API Claude"
        override val claudeBaseUrl = "URL de base Claude"
        override val ollamaNode = "Nœud Local Ollama"
        override val ollamaUrl = "URL Ollama"
        override val fallbackTitle = "Nœud de Secours"
        override val fallbackProvider = "Fournisseur de Secours"
        override val fallbackModel = "Modèle de Secours"
        override val ttsSettingsTitle = "Synthèse Vocale (TTS) & Paramètres"
        override val ttsRate = "Vitesse TTS"
        override val ttsPitch = "Hauteur TTS"
        override val defaultTranslator = "Aide à la traduction"
        override val defaultTranslatorDesc = "Affiche toujours la traduction immédiatement."
        override val saveConfig = "Enregistrer"
        override val saveSuccess = "Configuration enregistrée avec succès !"
        override val uiLanguageLabel = "Langue de l'interface"
        override val uiLanguageDesc = "Choisissez la langue de l'application."

        override val convLabs = "Labos de Conversation"
        override val newSessionTitle = "Nouvelle Session"
        override val newSessionDesc = "Personnalisez vos objectifs et entraînez-vous !"
        override val initSession = "Initialiser la session"
        override val sessionNamePlaceholder = "Nom de la session (ex: Commander au café)"
        override val targetLanguage = "Langue cible"
        override val difficultyLevel = "Niveau de difficulté"
        override val beginBtn = "Commencer la discussion"
        override val sessionHistoryLogs = "Historique des sessions"
        override val practicePrefix = "Pratique"
        override val asrEnabled = "Activer le modèle ASR"
        override val ttsEnabled = "Activer le modèle TTS"
        override val defaultAsrDesc = "Désactivé utilise la reconnaissance vocale du système."
        override val defaultTtsDesc = "Désactivé utilise la synthèse vocale du système."
    }

    private val spanish = object : Dictionary {
        override val tabChat = "Chat"
        override val tabVocab = "Vocabulario"
        override val tabReports = "Informes"
        override val tabSessions = "Sesiones"
        override val tabSettings = "Ajustes"

        override val chatLab = "Lab de Chat"
        override val ttsStatus = "Estado TTS"
        override val thinking = "Pensando..."
        override val hideTranslation = "Ocultar traducción"
        override val tapForTranslation = "Tocar para traducir"
        override val listening = "Escuchando..."
        override val analyzing = "Analizando..."
        override val replyIn = "Responder en"
        override val voiceInput = "Entrada de voz"
        override val send = "Enviar"
        override val holdToTalk = "Manten presionado para hablar, suelta para enviar"
        override val releaseToSend = "Suelta para enviar"
        override val slideUpToCancel = "Desliza hacia arriba para cancelar"
        override val releaseToCancel = "Suelta para cancelar"

        override val leitnerStudy = "Estudio Leitner"
        override val myDictionary = "Mi Diccionario"
        override val addWordFab = "Añadir palabra"
        override val addWordTitle = "Añadir al diccionario"
        override val wordLabel = "Palabra / Frase"
        override val translationLabel = "Traducción"
        override val definitionLabel = "Definición (Opcional)"
        override val exampleLabel = "Ejemplo (Opcional)"
        override val addBtn = "Añadir"
        override val cancelBtn = "Cancelar"
        override val allCaughtUp = "¡Todo al día!"
        override val noDueCardsDesc = "No hay tarjetas pendientes por revisar en este momento. ¡Buen trabajo!"
        override val dueReview = "Pendiente"
        override val revealDefinition = "Toca para ver la definición"
        override val flipBack = "Toca para voltear"
        override val forgot = "Olvidado"
        override val remembered = "Recordado"
        override val noVocabTitle = "Sin vocabulario"
        override val noVocabDesc = "Al chatear con OmniLingua, las palabras difíciles se agregarán aquí automáticamente."

        override val reportsTitle = "Correcciones de Gramática"
        override val competencyTitle = "Análisis de Competencia"
        override val grammarAccuracy = "Precisión Gramatical"
        override val fluency = "Fluidez"
        override val vocabComplexity = "Complejidad del Vocabulario"
        override val sentences = "Oraciones"
        override val grammarFixes = "Correcciones"
        override val grade = "Nivel"
        override val grammarWarning = "Advertencia"
        override val listenCorrection = "Escuchar corrección"
        override val originalError = "Error original"
        override val correctedExpression = "Expresión corregida"
        override val tutorExplanation = "Explicación del tutor:"
        override val grammarPerfectTitle = "¡Tu gramática es perfecta!"
        override val grammarPerfectDesc = "No se han detectado errores gramaticales aún. ¡Sigue practicando!"

        override val activeLlmNode = "Nodo LLM Activo"
        override val activeProvider = "Proveedor Activo"
        override val modelIdentifier = "Identificador del Modelo"
        override val apiKeyManagement = "Gestión de Claves API"
        override val apiKeyDesc = "Las claves se guardan de forma segura solo en este dispositivo."
        override val geminiApiKey = "Clave API Gemini"
        override val openaiApiKey = "Clave API OpenAI"
        override val openaiBaseUrl = "URL Base OpenAI"
        override val claudeApiKey = "Clave API Claude"
        override val claudeBaseUrl = "URL Base Claude"
        override val ollamaNode = "Nodo Local Ollama"
        override val ollamaUrl = "URL Base Ollama"
        override val fallbackTitle = "Nodo de Respaldo"
        override val fallbackProvider = "Proveedor de Respaldo"
        override val fallbackModel = "Modelo de Respaldo"
        override val ttsSettingsTitle = "Síntesis de Voz (TTS) y Ajustes"
        override val ttsRate = "Velocidad TTS"
        override val ttsPitch = "Tono TTS"
        override val defaultTranslator = "Asistente de traducción"
        override val defaultTranslatorDesc = "Muestra siempre la traducción de inmediato."
        override val saveConfig = "Guardar Configuración"
        override val saveSuccess = "¡Configuración guardada con éxito!"
        override val uiLanguageLabel = "Idioma de la interfaz"
        override val uiLanguageDesc = "Selecciona el idioma para la interfaz de la aplicación."

        override val convLabs = "Laboratorios de Conversación"
        override val newSessionTitle = "Nueva Sesión"
        override val newSessionDesc = "¡Personaliza tus objetivos y practica!"
        override val initSession = "Inicializar Sesión"
        override val sessionNamePlaceholder = "Nombre de la sesión (ej. Pedir en el café)"
        override val targetLanguage = "Idioma Objetivo"
        override val difficultyLevel = "Nivel de Dificultad"
        override val beginBtn = "Iniciar Conversación"
        override val sessionHistoryLogs = "Historial de Sesiones"
        override val practicePrefix = "Práctica"
        override val asrEnabled = "Habilitar modelo ASR"
        override val ttsEnabled = "Habilitar modelo TTS"
        override val defaultAsrDesc = "Desactivado usará el reconocimiento de voz del sistema."
        override val defaultTtsDesc = "Desactivado usará la síntesis de voz del sistema."
    }

    private val german = object : Dictionary {
        override val tabChat = "Chat"
        override val tabVocab = "Vokabeln"
        override val tabReports = "Berichte"
        override val tabSessions = "Sitzungen"
        override val tabSettings = "Einstellungen"

        override val chatLab = "Chat-Labor"
        override val ttsStatus = "TTS Status"
        override val thinking = "Denkt nach..."
        override val hideTranslation = "Übersetzung ausblenden"
        override val tapForTranslation = "Tippen für Übersetzung"
        override val listening = "Hört zu..."
        override val analyzing = "Analysiert..."
        override val replyIn = "Antworten auf"
        override val voiceInput = "Spracheingabe"
        override val send = "Senden"
        override val holdToTalk = "Gedrückt halten zum Sprechen, Loslassen zum Senden"
        override val releaseToSend = "Loslassen zum Senden"
        override val slideUpToCancel = "Nach oben wischen zum Abbrechen"
        override val releaseToCancel = "Loslassen zum Abbrechen"

        override val leitnerStudy = "Leitner-Lernen"
        override val myDictionary = "Mein Wörterbuch"
        override val addWordFab = "Wort hinzufügen"
        override val addWordTitle = "Zum Wörterbuch hinzufügen"
        override val wordLabel = "Wort / Phrase"
        override val translationLabel = "Übersetzung"
        override val definitionLabel = "Definition (Optional)"
        override val exampleLabel = "Beispielsatz (Optional)"
        override val addBtn = "Hinzufügen"
        override val cancelBtn = "Abbrechen"
        override val allCaughtUp = "Alles erledigt!"
        override val noDueCardsDesc = "Zurzeit stehen keine Vokabeln zur Wiederholung an. Gute Arbeit!"
        override val dueReview = "Fällig"
        override val revealDefinition = "Tippen um Definition anzuzeigen"
        override val flipBack = "Tippen um umzudrehen"
        override val forgot = "Vergessen"
        override val remembered = "Gewusst"
        override val noVocabTitle = "Keine Vokabeln vorhanden"
        override val noVocabDesc = "Beim Chatten mit OmniLingua werden schwierige Wörter automatisch hier als Karteikarten gespeichert!"

        override val reportsTitle = "Grammatik & Korrekturen"
        override val competencyTitle = "Sprachkompetenz-Analyse"
        override val grammarAccuracy = "Grammatikgenauigkeit"
        override val fluency = "Flüssigkeit"
        override val vocabComplexity = "Wortschatzkomplexität"
        override val sentences = "Sätze"
        override val grammarFixes = "Korrekturen"
        override val grade = "Note"
        override val grammarWarning = "Grammatikwarnung"
        override val listenCorrection = "Korrektur anhören"
        override val originalError = "Ursprünglicher Fehler"
        override val correctedExpression = "Korrigierter Ausdruck"
        override val tutorExplanation = "Tutor-Erklärung:"
        override val grammarPerfectTitle = "Ihre Grammatik ist perfekt!"
        override val grammarPerfectDesc = "Es wurden noch keine Grammatikfehler erkannt. Üben Sie weiter!"

        override val activeLlmNode = "Aktiver LLM-Knoten"
        override val activeProvider = "Aktiver Anbieter"
        override val modelIdentifier = "Modell-ID"
        override val apiKeyManagement = "API-Schlüssel-Verwaltung"
        override val apiKeyDesc = "Schlüssel werden sicher nur auf diesem Gerät gespeichert."
        override val geminiApiKey = "Gemini API-Schlüssel"
        override val openaiApiKey = "OpenAI API-Schlüssel"
        override val openaiBaseUrl = "OpenAI Basis-URL"
        override val claudeApiKey = "Claude API-Schlüssel"
        override val claudeBaseUrl = "Claude Basis-URL"
        override val ollamaNode = "Lokaler Ollama-Knoten"
        override val ollamaUrl = "Ollama-URL"
        override val fallbackTitle = "Fallback-Knoten"
        override val fallbackProvider = "Fallback-Anbieter"
        override val fallbackModel = "Fallback Modell-ID"
        override val ttsSettingsTitle = "Sprachsynthese (TTS) & UI"
        override val ttsRate = "TTS-Geschwindigkeit"
        override val ttsPitch = "TTS-Tonhöhe"
        override val defaultTranslator = "Standard-Übersetzungshilfe"
        override val defaultTranslatorDesc = "Zeigt immer sofort die Muttersprachen-Übersetzung an."
        override val saveConfig = "Konfiguration speichern"
        override val saveSuccess = "Konfiguration erfolgreich gespeichert!"
        override val uiLanguageLabel = "UI-Sprache"
        override val uiLanguageDesc = "Wählen Sie die Sprache für die App-Benutzeroberfläche."

        override val convLabs = "Konversations-Labore"
        override val newSessionTitle = "Neue Sitzung"
        override val newSessionDesc = "Passen Sie Ziele und Schwierigkeitsgrad an!"
        override val initSession = "Sitzung starten"
        override val sessionNamePlaceholder = "Sitzungsname (z. B. Im Café bestellen)"
        override val targetLanguage = "Zielsprache"
        override val difficultyLevel = "Schwierigkeitsgrad"
        override val beginBtn = "Gespräch beginnen"
        override val sessionHistoryLogs = "Sitzungsverlauf"
        override val practicePrefix = "Übung"
        override val asrEnabled = "ASR-Modell aktivieren"
        override val ttsEnabled = "TTS-Modell aktivieren"
        override val defaultAsrDesc = "Deaktiviert verwendet die integrierte Spracherkennung des Systems."
        override val defaultTtsDesc = "Deaktiviert verwendet die integrierte Sprachsynthese des Systems."
    }

    fun get(lang: String): Dictionary {
        return when (lang.lowercase()) {
            "zh", "chinese" -> chinese
            "ja", "japanese" -> japanese
            "fr", "french" -> french
            "es", "spanish" -> spanish
            "de", "german" -> german
            else -> english
        }
    }
}
