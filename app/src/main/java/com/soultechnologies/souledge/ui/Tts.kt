package com.soultechnologies.souledge.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.concurrent.Executors

/**
 * The phone's own Arabic voice, used for one short line at a time.
 *
 * Every part of this runs on one background thread and nothing here is allowed to
 * touch the main thread. Building the speech engine means binding to another app's
 * service, and on a slow phone that can take seconds: done on the main thread it
 * froze the 3D editor long enough for Android to put an "isn't responding" dialog on
 * his screen. So the engine is only built when a line is actually spoken, and it is
 * built off the main thread.
 *
 * If the phone has no Arabic voice, this stays silent and the app carries on.
 */
class Speaker(context: Context) {

    private val app = context.applicationContext
    private val worker = Executors.newSingleThreadExecutor { r ->
        Thread(r, "guide-voice").apply { isDaemon = true }
    }

    @Volatile private var engine: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var starting = false
    @Volatile private var closed = false

    private fun ensureEngine() {
        if (ready || starting || closed) return
        starting = true
        engine = TextToSpeech(app) { status ->
            // This callback arrives on the main thread: hand it straight back.
            worker.execute {
                val e = engine
                if (status == TextToSpeech.SUCCESS && e != null) {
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
                starting = false
            }
        }
    }

    /** Speaks one line. Returns at once: the work happens on the voice thread. */
    fun say(text: String) {
        if (text.isBlank() || closed) return
        worker.execute {
            ensureEngine()
            val e = engine ?: return@execute
            if (!ready) return@execute
            e.setSpeechRate(0.96f)
            e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "guide")
        }
    }

    fun stop() {
        if (closed) return
        worker.execute { engine?.stop() }
    }

    fun close() {
        closed = true
        worker.execute {
            engine?.stop()
            engine?.shutdown()
            engine = null
            ready = false
        }
    }
}
