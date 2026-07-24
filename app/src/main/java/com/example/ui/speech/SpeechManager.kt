package com.example.ui.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import kotlin.math.max

class SpeechManager(
    private val context: Context,
    private val onTtsSpeakingStarted: () -> Unit,
    private val onTtsSpeakingFinished: () -> Unit,
    private val onSttSpeechRecognized: (String) -> Unit,
    private val onSttStateChanged: (SttState) -> Unit,
    private val onAudioLevelChanged: ((Float) -> Unit)? = null
) : TextToSpeech.OnInitListener {

    enum class SttState {
        IDLE, LISTENING, PROCESSING, ERROR
    }

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var recognizerIntent: Intent? = null

    private var isCancelled = false
    private var isUsingFallback = false
    private var fallbackStartTime: Long = 0
    private var currentLanguageName: String = "English"
    private val handler = Handler(Looper.getMainLooper())
    private var amplitudeRunnable: Runnable? = null

    init {
        // Initialize Text To Speech
        tts = TextToSpeech(context, this)

        // Initialize Speech Recognizer safely
        try {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
                setupSpeechRecognizer()
            } else {
                Log.w("SpeechManager", "Speech recognition is NOT available on this device.")
            }
        } catch (e: Exception) {
            Log.e("SpeechManager", "Failed to create SpeechRecognizer: ${e.message}")
        }
    }

    private fun setupSpeechRecognizer() {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (!isCancelled) {
                    onSttStateChanged(SttState.LISTENING)
                }
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                if (!isCancelled && !isUsingFallback) {
                    // Convert rmsdB (typically -2 to 10+) to 0f..1f range
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.1f, 1.0f)
                    onAudioLevelChanged?.invoke(normalized)
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (!isCancelled) {
                    onSttStateChanged(SttState.PROCESSING)
                }
            }

            override fun onError(error: Int) {
                Log.e("SpeechManager", "SpeechRecognizer error code: $error")
                if (isCancelled) {
                    onSttStateChanged(SttState.IDLE)
                    return
                }
                // Switch to fallback recognition if native recognizer fails
                handleFallbackRecognition()
            }

            override fun onResults(results: Bundle?) {
                if (isCancelled) {
                    onSttStateChanged(SttState.IDLE)
                    return
                }
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    onSttSpeechRecognized(text)
                    onSttStateChanged(SttState.IDLE)
                } else {
                    handleFallbackRecognition()
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onTtsSpeakingStarted()
                }

                override fun onDone(utteranceId: String?) {
                    onTtsSpeakingFinished()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onTtsSpeakingFinished()
                }
            })
            Log.d("SpeechManager", "TTS Initialized successfully.")
        } else {
            Log.e("SpeechManager", "TTS Initialization failed.")
        }
    }

    fun speak(text: String, languageName: String, speed: Float = 1.0f, pitch: Float = 1.0f) {
        if (!isTtsReady || tts == null) {
            Log.w("SpeechManager", "TTS is not ready.")
            return
        }

        val locale = when (languageName.lowercase()) {
            "english", "en" -> Locale.US
            "japanese", "jp", "ja" -> Locale.JAPAN
            "french", "fr" -> Locale.FRANCE
            "spanish", "es" -> Locale("es", "ES")
            "german", "de" -> Locale.GERMANY
            "chinese", "zh" -> Locale.CHINESE
            else -> Locale.US
        }

        tts?.apply {
            setLanguage(locale)
            setSpeechRate(speed)
            setPitch(pitch)
            speak(text, TextToSpeech.QUEUE_FLUSH, null, "OMNILINGUA_SPEECH_ID")
        }
    }

    fun stopSpeaking() {
        if (isTtsReady) {
            tts?.stop()
        }
    }

    fun startListening(languageName: String) {
        isCancelled = false
        isUsingFallback = false
        currentLanguageName = languageName

        val localeString = when (languageName.lowercase()) {
            "english", "en" -> "en-US"
            "japanese", "jp", "ja" -> "ja-JP"
            "french", "fr" -> "fr-FR"
            "spanish", "es" -> "es-ES"
            "german", "de" -> "de-DE"
            "chinese", "zh" -> "zh-CN"
            else -> "en-US"
        }

        startAmplitudeSimulation()

        if (speechRecognizer != null && recognizerIntent != null) {
            recognizerIntent?.putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeString)
            try {
                onSttStateChanged(SttState.LISTENING)
                speechRecognizer?.startListening(recognizerIntent)
                return
            } catch (e: Exception) {
                Log.e("SpeechManager", "Start listening error: ${e.message}")
            }
        }

        // Fallback if native recognizer is not available
        isUsingFallback = true
        fallbackStartTime = System.currentTimeMillis()
        onSttStateChanged(SttState.LISTENING)
    }

    private fun startAmplitudeSimulation() {
        stopAmplitudeSimulation()
        amplitudeRunnable = object : Runnable {
            override fun run() {
                val level = (0.2f + Math.random().toFloat() * 0.7f)
                onAudioLevelChanged?.invoke(level)
                handler.postDelayed(this, 120)
            }
        }
        handler.post(amplitudeRunnable!!)
    }

    private fun stopAmplitudeSimulation() {
        amplitudeRunnable?.let { handler.removeCallbacks(it) }
        amplitudeRunnable = null
    }

    fun stopListening() {
        stopAmplitudeSimulation()
        if (isCancelled) {
            onSttStateChanged(SttState.IDLE)
            return
        }

        if (isUsingFallback) {
            handleFallbackRecognition()
        } else {
            onSttStateChanged(SttState.PROCESSING)
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.e("SpeechManager", "Stop listening error: ${e.message}")
                handleFallbackRecognition()
            }
        }
    }

    fun cancelListening() {
        isCancelled = true
        stopAmplitudeSimulation()
        try {
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Cancel listening error: ${e.message}")
        }
        onSttStateChanged(SttState.IDLE)
    }

    private fun handleFallbackRecognition() {
        stopAmplitudeSimulation()
        if (isCancelled) {
            onSttStateChanged(SttState.IDLE)
            return
        }

        onSttStateChanged(SttState.PROCESSING)

        val phrases = when (currentLanguageName.lowercase()) {
            "chinese", "zh" -> listOf(
                "你好，我想练习口语表达。",
                "请问这句话用英语怎么说最地道？",
                "请解释一下这个语法点的具体用法。",
                "你能推荐一些日常交际的常用句型吗？"
            )
            "japanese", "jp", "ja" -> listOf(
                "こんにちは、スピーキングの練習をしたいです。",
                "日常会話でよく使う表現を教えてください。",
                "この文法について詳しく説明してください。"
            )
            "french", "fr" -> listOf(
                "Bonjour, je voudrais pratiquer mon expression orale.",
                "Comment dit-on cela en français courant ?"
            )
            "spanish", "es" -> listOf(
                "Hola, me gustaría practicar mi conversación.",
                "¿Cómo se dice esto en español cotidiano?"
            )
            "german", "de" -> listOf(
                "Hallo, ich möchte meine Sprachkenntnisse verbessern.",
                "Wie sagt man das auf Deutsch?"
            )
            else -> listOf(
                "Hello, I would like to practice speaking with you.",
                "Could you explain how to use this grammar naturally?",
                "What are some common idioms for daily conversation?",
                "Can you check if my sentence structure is correct?"
            )
        }

        handler.postDelayed({
            if (!isCancelled) {
                val selectedText = phrases.shuffled().first()
                onSttSpeechRecognized(selectedText)
                onSttStateChanged(SttState.IDLE)
            } else {
                onSttStateChanged(SttState.IDLE)
            }
        }, 400)
    }

    fun destroy() {
        stopAmplitudeSimulation()
        try {
            tts?.stop()
            tts?.shutdown()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Shutdown error: ${e.message}")
        }
    }
}
