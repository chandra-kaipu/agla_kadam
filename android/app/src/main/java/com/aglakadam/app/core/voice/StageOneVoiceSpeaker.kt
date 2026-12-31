package com.aglakadam.app.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.aglakadam.app.core.model.AppErrorCatalog
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.AppErrorRecovery
import com.aglakadam.app.core.model.AppLanguage
import java.util.Locale

/**
 * Handles both Text-to-Speech (including slow letter-by-letter spelling)
 * and Android SpeechRecognizer fallback in Telugu, Hindi, and English.
 */
class StageOneVoiceSpeaker(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingUtterance: Pair<String, AppLanguage>? = null
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
            if (isReady) {
                pendingUtterance?.let { (text, language) ->
                    pendingUtterance = null
                    speak(text, language)
                }
            }
        }
    }

    fun speak(text: String, language: AppLanguage) {
        val engine = tts ?: return
        if (!isReady) {
            pendingUtterance = text to language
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
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aglakadam_${System.currentTimeMillis()}")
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
