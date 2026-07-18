package com.example.ui.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class SpeechManager(
    private val context: Context,
    private val onTtsSpeakingStarted: () -> Unit,
    private val onTtsSpeakingFinished: () -> Unit,
    private val onSttSpeechRecognized: (String) -> Unit,
    private val onSttStateChanged: (SttState) -> Unit
) : TextToSpeech.OnInitListener {

    enum class SttState {
        IDLE, LISTENING, PROCESSING, ERROR
    }

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var recognizerIntent: Intent? = null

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
                onSttStateChanged(SttState.LISTENING)
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                onSttStateChanged(SttState.PROCESSING)
            }

            override fun onError(error: Int) {
                val errMsg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissions required"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No match found"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                    else -> "Unknown speech recognizer error: $error"
                }
                Log.e("SpeechManager", errMsg)
                onSttStateChanged(SttState.ERROR)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotEmpty()) {
                    onSttSpeechRecognized(text)
                }
                onSttStateChanged(SttState.IDLE)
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

        // Determine Locale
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
        if (speechRecognizer == null || recognizerIntent == null) {
            Log.w("SpeechManager", "Speech recognizer not available, triggering simulation fallback.")
            onSttStateChanged(SttState.ERROR)
            return
        }

        val localeString = when (languageName.lowercase()) {
            "english", "en" -> "en-US"
            "japanese", "jp", "ja" -> "ja-JP"
            "french", "fr" -> "fr-FR"
            "spanish", "es" -> "es-ES"
            "german", "de" -> "de-DE"
            "chinese", "zh" -> "zh-CN"
            else -> "en-US"
        }

        recognizerIntent?.putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeString)
        try {
            speechRecognizer?.startListening(recognizerIntent)
        } catch (e: Exception) {
            Log.e("SpeechManager", "Start listening error: ${e.message}")
            onSttStateChanged(SttState.ERROR)
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Stop listening error: ${e.message}")
        }
    }

    fun destroy() {
        try {
            tts?.stop()
            tts?.shutdown()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Shutdown error: ${e.message}")
        }
    }
}
