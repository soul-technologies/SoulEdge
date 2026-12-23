package com.soultechnologies.souledge.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * The phone's own Arabic voice, used for one short line at a time. If the phone has
 * no Arabic voice installed, this stays silent and the app carries on: a missing
 * voice must never be a reason a screen fails to open.
 */
class Speaker(context: Context) {

    private var engine: TextToSpeech? = null
    private var ready = false

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val e = engine
                if (e != null) {
                    val eg = e.setLanguage(Locale("ar", "EG"))
                    ready = if (eg == TextToSpeech.LANG_MISSING_DATA ||
                        eg == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        val ar = e.setLanguage(Locale("ar"))
                        ar != TextToSpeech.LANG_MISSING_DATA &&
                            ar != TextToSpeech.LANG_NOT_SUPPORTED
                    } else {
                        true
                    }
                }
            }
        }
    }

    fun say(text: String) {
        if (!ready) return
        val e = engine ?: return
        if (text.isBlank()) return
        e.setSpeechRate(0.96f)
        e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "guide")
    }

    fun stop() {
        engine?.stop()
    }

    fun close() {
        engine?.stop()
        engine?.shutdown()
        engine = null
        ready = false
    }
}
