package com.aglakadam.app.core.voice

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
import com.aglakadam.app.core.model.AppErrorCatalog
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.AppErrorRecovery
import com.aglakadam.app.core.model.AppLanguage
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Handles both Text-to-Speech (including slow letter-by-letter spelling)
 * and Android SpeechRecognizer fallback in Telugu, Hindi, and English.
 */
class StageOneVoiceSpeaker(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingUtterance: Triple<String, AppLanguage, (() -> Unit)?>? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val utteranceSeq = AtomicLong(0L)
    private val completionCallbacks = ConcurrentHashMap<String, () -> Unit>()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
            if (isReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        notifyUtteranceComplete(utteranceId)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        notifyUtteranceComplete(utteranceId)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        notifyUtteranceComplete(utteranceId)
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        notifyUtteranceComplete(utteranceId)
                    }
                })
                pendingUtterance?.let { (text, language, onDone) ->
                    pendingUtterance = null
                    speak(text, language, onDone)
                }
            }
        }
    }

    private fun notifyUtteranceComplete(utteranceId: String?) {
        val cb = utteranceId?.let { completionCallbacks.remove(it) } ?: return
        mainHandler.post { cb() }
    }

    fun speak(text: String, language: AppLanguage, onDone: (() -> Unit)? = null) {
        val engine = tts
        if (engine == null) {
            onDone?.invoke()
            return
        }
        if (!isReady) {
            pendingUtterance = Triple(text, language, onDone)
            return
        }
        val locale = Locale.forLanguageTag(language.bcp47)
        val availability = engine.isLanguageAvailable(locale)
        engine.language = if (availability >= TextToSpeech.LANG_AVAILABLE) {
            locale
        } else {
            Locale.forLanguageTag("en-IN")
        }
        engine.setSpeechRate(0.88f)
        val utteranceId = "aglakadam_${utteranceSeq.incrementAndGet()}"
        if (onDone != null) {
            completionCallbacks[utteranceId] = onDone
        }
        val status = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (status != TextToSpeech.SUCCESS) {
            notifyUtteranceComplete(utteranceId)
        }
    }

    /**
     * Speaks characters one by one (e.g. "S, B, I, N, zero, zero, zero, 1, 2, 3, 4")
     * so elderly users can copy account numbers, IFSC codes, and English names accurately.
     */
    fun speakLetterByLetter(rawValue: String, language: AppLanguage) {
        val cleaned = rawValue.trim()
        if (cleaned.isEmpty()) return
        val spaced = cleaned.map { ch ->
            when {
                ch == '0' -> "zero"
                ch == ' ' -> "space"
                else -> ch.toString()
            }
        }.joinToString(", ... ")
        speak(spaced, language)
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context.applicationContext)

    fun startListening(
        language: AppLanguage,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (AppErrorRecovery) -> Unit
    ) {
        if (!isSpeechRecognitionAvailable()) {
            onError(AppErrorCatalog.build(AppErrorKind.UNHEARD_SPEECH, language))
            return
        }

        stopListening()
        stop()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                val kind = when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> AppErrorKind.PERMISSION_DENIED
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> AppErrorKind.NO_INTERNET
                    else -> AppErrorKind.UNHEARD_SPEECH
                }
                val recovery = AppErrorCatalog.build(kind, language)
                speak(recovery.spokenNextStep, language)
                onError(recovery)
            }

            override fun onResults(results: Bundle?) {
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isBlank()) {
                    val recovery = AppErrorCatalog.build(AppErrorKind.UNHEARD_SPEECH, language)
                    speak(recovery.spokenNextStep, language)
                    onError(recovery)
                } else {
                    onFinalResult(spoken)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    onPartialResult(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            // Extra patience for elderly speakers pausing mid-sentence
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun stop() {
        pendingUtterance = null
        completionCallbacks.clear()
        tts?.stop()
    }

    fun shutdown() {
        stopListening()
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
