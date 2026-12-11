package com.aglakadam.app.core.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import com.aglakadam.app.core.model.AppLanguage
import java.util.Locale

class StageOneVoiceSpeaker(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingUtterance: Pair<String, AppLanguage>? = null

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
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = locale
        } else {
            engine.language = Locale.forLanguageTag("en-IN")
        }
        engine.setSpeechRate(0.90f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aglakadam_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
