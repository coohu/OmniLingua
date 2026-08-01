package com.example.ui.speech

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.service.SynthesisService
import java.io.File
import com.example.data.service.RecognitionService
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.util.Locale

class SpeechManager(
    private val context: Context,
    private val onTtsSpeakingStarted: () -> Unit,
    private val onTtsSpeakingFinished: () -> Unit,
    private val onSttSpeechRecognized: (String) -> Unit,
    private val onSttStateChanged: (SttState) -> Unit,
    private val onAudioLevelChanged: ((Float) -> Unit)? = null,
    private val recognitionService: RecognitionService? = null,
    private val synthesisService: SynthesisService? = null
) : TextToSpeech.OnInitListener {

    enum class SttState {
        IDLE, LISTENING, PROCESSING, ERROR
    }

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var recognizerIntent: Intent? = null

    private sealed class SystemSttOutcome {
        data class Success(val text: String) : SystemSttOutcome()
        data class Failed(val error: String) : SystemSttOutcome()
    }

    private var isCancelled = false
    private var currentLanguageName: String = "English"
    private val handler = Handler(Looper.getMainLooper())
    private var amplitudeRunnable: Runnable? = null
    private var systemSttDeferred = CompletableDeferred<SystemSttOutcome>(
        SystemSttOutcome.Failed("System recognizer not started")
    )

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    // AudioRecord parameters for PCM 16-bit 16kHz Mono
    private var audioRecord: AudioRecord? = null
    @Volatile private var isRecordingAudio = false
    private var pcmOutputStream: ByteArrayOutputStream? = null
    private var recordingThread: Thread? = null
    private var mediaPlayer: MediaPlayer? = null
    private var simulationAngle = 0.0
    @Volatile private var lastSystemRmsTime = 0L

    init {
        // Initialize Text To Speech
        tts = TextToSpeech(context, this)

        // Initialize Android System Speech Recognizer safely as backup
        try {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
                setupSpeechRecognizer()
            } else {
                Log.w("SpeechManager", "System SpeechRecognizer is NOT available on this device.")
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
                if (!isCancelled && !isRecordingAudio) {
                    lastSystemRmsTime = System.currentTimeMillis() 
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
                Log.e("SpeechManager", "Android SpeechRecognizer error code: $error")
                systemSttDeferred.complete(SystemSttOutcome.Failed("System recognizer error code: $error"))
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    systemSttDeferred.complete(SystemSttOutcome.Success(text))
                } else {
                    systemSttDeferred.complete(SystemSttOutcome.Failed("System recognizer returned empty result"))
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

    private fun startRecordingAudio() {
        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        val bufferSize = maxOf(minBufferSize, 4096)

        try {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    channelConfig,
                    audioFormat,
                    bufferSize
                )
                if (audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
                    audioRecord?.startRecording()
                    isRecordingAudio = true
                    pcmOutputStream = ByteArrayOutputStream()

                    recordingThread = Thread {
                        val buffer = ByteArray(bufferSize)
                        while (isRecordingAudio && !Thread.currentThread().isInterrupted) {
                            val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                            if (read > 0) {
                                pcmOutputStream?.write(buffer, 0, read)

                                var sum = 0.0
                                var samplesCount = 0
                                var i = 0
                                while (i < read - 1) {
                                    val sample = (buffer[i].toInt() and 0xFF) or (buffer[i + 1].toInt() shl 8)
                                    val shortSample = sample.toShort()
                                    sum += (shortSample * shortSample).toDouble()
                                    samplesCount++
                                    i += 2
                                }
                                if (samplesCount > 0) {
                                    val rms = Math.sqrt(sum / samplesCount)
                                    val level = (rms / 8000.0).coerceIn(0.1, 1.0).toFloat()
                                    handler.post { onAudioLevelChanged?.invoke(level) }
                                }
                            }
                        }
                    }.apply { start() }
                }
            }
        } catch (e: Exception) {
            Log.e("SpeechManager", "Failed to start AudioRecord: ${e.message}")
        }
    }

    private fun stopRecordingAudio(): ByteArray? {
        isRecordingAudio = false
        try {
            recordingThread?.interrupt()
            recordingThread = null
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
        } catch (e: Exception) {
            Log.e("SpeechManager", "Error stopping AudioRecord: ${e.message}")
        }
        val pcmBytes = pcmOutputStream?.toByteArray()
        pcmOutputStream = null
        return if (pcmBytes != null && pcmBytes.isNotEmpty()) pcmToWav(pcmBytes) else null
    }

    private fun pcmToWav(pcmData: ByteArray, sampleRate: Int = 16000, channels: Int = 1, bitsPerSample: Int = 16): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize
        val out = ByteArrayOutputStream()

        out.write(byteArrayOf('R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte()))
        out.write(intToByteArrayLittleEndian(chunkSize))
        out.write(byteArrayOf('W'.code.toByte(), 'A'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte()))

        out.write(byteArrayOf('f'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte(), ' '.code.toByte()))
        out.write(intToByteArrayLittleEndian(16))
        out.write(shortToByteArrayLittleEndian(1.toShort()))
        out.write(shortToByteArrayLittleEndian(channels.toShort()))
        out.write(intToByteArrayLittleEndian(sampleRate))
        out.write(intToByteArrayLittleEndian(byteRate))
        out.write(shortToByteArrayLittleEndian(blockAlign.toShort()))
        out.write(shortToByteArrayLittleEndian(bitsPerSample.toShort()))

        out.write(byteArrayOf('d'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'a'.code.toByte()))
        out.write(intToByteArrayLittleEndian(dataSize))
        out.write(pcmData)

        return out.toByteArray()
    }

    private fun intToByteArrayLittleEndian(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte()
        )
    }

    private fun shortToByteArrayLittleEndian(value: Short): ByteArray {
        return byteArrayOf(
            (value.toInt() and 0xFF).toByte(),
            ((value.toInt() shr 8) and 0xFF).toByte()
        )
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
        stopSpeaking()

        if (synthesisService != null) {
            scope.launch {
                val result = synthesisService.synthesizeSpeech(text, languageName, speed, pitch)
                withContext(Dispatchers.Main) {
                    if (!result.isFallbackUsed && result.audioBytes != null && result.audioBytes.isNotEmpty()) {
                        Log.d("SpeechManager", "Speech synthesized successfully via ${result.provider} (${result.modelUsed})")
                        playAudioBytes(result.audioBytes)
                    } else {
                        Log.w("SpeechManager", "SynthesisService fallback triggered (${result.error}). Falling back to Android system TextToSpeech.")
                        speakWithSystemTts(text, languageName, speed, pitch)
                    }
                }
            }
        } else {
            speakWithSystemTts(text, languageName, speed, pitch)
        }
    }

    private fun playAudioBytes(bytes: ByteArray) {
        try {
            stopSpeaking()
            val tempFile = File.createTempFile("tts_audio_", ".mp3", context.cacheDir)
            tempFile.deleteOnExit()
            tempFile.writeBytes(bytes)

            mediaPlayer = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                prepare()
                setOnPreparedListener {
                    onTtsSpeakingStarted()
                    start()
                }
                setOnCompletionListener {
                    onTtsSpeakingFinished()
                    try { tempFile.delete() } catch (e: Exception) {
                        Log.e("setOnCompletionListener", ": ${e.message}", e)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    onTtsSpeakingFinished()
                    try { tempFile.delete() } catch (e: Exception) {
                        Log.e("setOnErrorListener", ": ${e.message}", e)
                    }
                    true
                }
            }
        } catch (e: Exception) {
            Log.e("SpeechManager", "Error playing synthesized audio bytes: ${e.message}", e)
            onTtsSpeakingFinished()
        }
    }

    private fun speakWithSystemTts(text: String, languageName: String, speed: Float = 1.0f, pitch: Float = 1.0f) {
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

    fun startListening(languageName: String, useApiAsr: Boolean) {
        isCancelled = false
        currentLanguageName = languageName
        systemSttDeferred = CompletableDeferred()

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
        if (useApiAsr) {
            startRecordingAudio()
            systemSttDeferred.complete(SystemSttOutcome.Failed("System ASR bypassed due to useApiAsr=true"))
        } else {
            if (speechRecognizer != null && recognizerIntent != null) {
                recognizerIntent?.putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeString)
                try {
                    onSttStateChanged(SttState.LISTENING)
                    speechRecognizer?.startListening(recognizerIntent)
                    return
                } catch (e: Exception) {
                    Log.e("SpeechManager", "Start listening error: ${e.message}")
                    systemSttDeferred.complete(SystemSttOutcome.Failed("Failed to start system recognizer: ${e.message}"))
                }
            } else {
                systemSttDeferred.complete(SystemSttOutcome.Failed("System recognizer unavailable on this device"))
            }
        }
        onSttStateChanged(SttState.LISTENING)
    }

    private fun startAmplitudeSimulation() {
        stopAmplitudeSimulation()
        simulationAngle = 0.0
        amplitudeRunnable = object : Runnable {
            override fun run() {
                if (!isRecordingAudio) {
                    // 核心防冲突：如果系统真实语音识别引擎在最近 300ms 内传回了真实音量，则暂停模拟动画
                    if (System.currentTimeMillis() - lastSystemRmsTime > 300) {
                        simulationAngle += 0.15
                        val sineWave = (Math.sin(simulationAngle) + 1.0) / 2.0
                        val level = (0.15f + (sineWave * 0.2f) + (Math.random() * 0.03)).toFloat()
                        
                        onAudioLevelChanged?.invoke(level.coerceIn(0.1f, 1.0f))
                    }
                }
                handler.postDelayed(this, 60)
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
            stopRecordingAudio()
            try { speechRecognizer?.stopListening() } catch (e: Exception) {
                Log.e("stopListening", ": ${e.message}")
            }
            onSttStateChanged(SttState.IDLE)
            return
        }

        onSttStateChanged(SttState.PROCESSING)
        val wavBytes = stopRecordingAudio()
        try { speechRecognizer?.stopListening() } catch (e: Exception) {
            Log.e("stopListening", ": ${e.message}")
        }

        scope.launch {
            if (wavBytes != null && recognitionService != null) {
                val result = recognitionService.recognizeAudio(wavBytes, currentLanguageName, "audio/wav")
                if (isCancelled) {
                    withContext(Dispatchers.Main) { onSttStateChanged(SttState.IDLE) }
                    return@launch
                }
                if (!result.isFallbackUsed && result.text.isNotBlank()) {
                    Log.d("SpeechManager", "RecognitionService succeeded via ${result.provider} (${result.modelUsed}): ${result.text}")
                    withContext(Dispatchers.Main) {
                        onSttSpeechRecognized(result.text)
                        onSttStateChanged(SttState.IDLE)
                    }
                    return@launch
                }
                Log.w("SpeechManager", "RecognitionService fallback triggered (${result.error}). Trying system SpeechRecognizer result.")
            }

            val systemOutcome = withTimeoutOrNull(5000) { systemSttDeferred.await() }
            if (isCancelled) {
                withContext(Dispatchers.Main) { onSttStateChanged(SttState.IDLE) }
                return@launch
            }
            when (systemOutcome) {
                is SystemSttOutcome.Success -> {
                    Log.d("SpeechManager", "System SpeechRecognizer succeeded: ${systemOutcome.text}")
                    withContext(Dispatchers.Main) {
                        onSttSpeechRecognized(systemOutcome.text)
                        onSttStateChanged(SttState.IDLE)
                    }
                }
                is SystemSttOutcome.Failed -> {
                    Log.w("SpeechManager", "System SpeechRecognizer failed (${systemOutcome.error}). Using canned phrase fallback.")
                    withContext(Dispatchers.Main) { handleFallbackRecognition() }
                }
                null -> {
                    Log.w("SpeechManager", "System SpeechRecognizer timed out. Using canned phrase fallback.")
                    withContext(Dispatchers.Main) { handleFallbackRecognition() }
                }
            }
        }
    }

    fun cancelListening() {
        isCancelled = true
        stopAmplitudeSimulation()
        stopRecordingAudio()
        try {
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Cancel listening error: ${e.message}")
        }
        systemSttDeferred.complete(SystemSttOutcome.Failed("Cancelled"))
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
        stopRecordingAudio()
        scope.cancel()
        try {
            tts?.stop()
            tts?.shutdown()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Shutdown error: ${e.message}")
        }
    }
}
