package com.soultechnologies.souledge.data

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * The last thing that went wrong, kept where he can find it.
 *
 * Two things are recorded, because they are the two ways an app fails on a phone:
 *  - a crash: an exception that killed the app, with its message and the first lines
 *    of its trace;
 *  - a freeze: the main thread stopped answering long enough for Android to show its
 *    "isn't responding" dialog. That is not a crash and it leaves nothing behind, so
 *    a small watchdog on a background thread notices it and writes it down.
 *
 * The point is that he never has to dig for a log to tell us something broke: the app
 * keeps the reason and hands it over with one tap.
 */
object LastFault {

    private const val FILE = "last_fault.txt"
    private val where = AtomicReference("التطبيق")

    /** Which screen he is on, so a freeze can say where it happened. */
    fun setWhere(label: String) {
        where.set(label)
    }

    fun install(context: Context) {
        val app = context.applicationContext

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                save(
                    app,
                    buildString {
                        appendLine("عطل مفاجئ (crash)")
                        appendLine(facts(app))
                        appendLine("الشاشة: ${where.get()}")
                        appendLine("النوع: ${error.javaClass.name}")
                        appendLine("الرسالة: ${error.message ?: "-"}")
                        appendLine()
                        appendLine(trace(error))
                    }
                )
            }
            previous?.uncaughtException(thread, error)
        }

        startWatchdog(app)
    }

    private fun startWatchdog(app: Context) {
        val main = Handler(Looper.getMainLooper())
        val thread = Thread {
            var alreadyWritten = false
            while (true) {
                val asked = SystemClock.uptimeMillis()
                val answered = AtomicBoolean(false)
                main.post { answered.set(true) }
                Thread.sleep(1200)
                if (!answered.get()) {
                    // The main thread has not run a single task for over a second.
                    // Give it up to eight more before calling it a freeze.
                    var waited = 0L
                    while (!answered.get() && waited < 8000) {
                        Thread.sleep(250)
                        waited += 250
                    }
                    if (!answered.get() && !alreadyWritten) {
                        alreadyWritten = true
                        val seconds = (SystemClock.uptimeMillis() - asked) / 1000.0
                        runCatching {
                            save(
                                app,
                                buildString {
                                    appendLine("التطبيق اتجمّد (freeze / ANR)")
                                    appendLine(facts(app))
                                    appendLine("الشاشة: ${where.get()}")
                                    appendLine(
                                        "المدة: " + String.format(Locale.US, "%.1f", seconds) + " ثانية"
                                    )
                                    appendLine()
                                    appendLine("مفيش تفاصيل زيادة: ده تجميد في الخيط الرئيسي، مش عطل.")
                                }
                            )
                        }
                    }
                } else {
                    alreadyWritten = false
                }
                Thread.sleep(1500)
            }
        }
        thread.isDaemon = true
        thread.name = "last-fault-watch"
        thread.start()
    }

    private fun facts(app: Context): String {
        val version = runCatching {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName
        }.getOrNull() ?: "-"
        val when_ = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        return "الإصدار: $version · ${Build.MANUFACTURER} ${Build.MODEL} · أندرويد ${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT})\nالوقت: $when_"
    }

    private fun trace(error: Throwable): String =
        error.stackTrace.take(24).joinToString("\n") { "  at $it" }

    private fun file(app: Context): File = File(app.filesDir, FILE)

    fun read(context: Context): String? {
        val f = file(context.applicationContext)
        return if (f.exists()) runCatching { f.readText() }.getOrNull() else null
    }

    fun clear(context: Context) {
        runCatching { file(context.applicationContext).delete() }
    }

    /** Something that went wrong without killing the app, written where he can send it. */
    fun record(context: Context, title: String, detail: String) {
        val app = context.applicationContext
        runCatching {
            save(
                app,
                buildString {
                    appendLine(title)
                    appendLine(facts(app))
                    appendLine("الشاشة: ${where.get()}")
                    appendLine()
                    appendLine(detail)
                }
            )
        }
    }

    /** Only used by the screenshot pass, to show the shape of a real entry. */
    fun writeSample(context: Context) {
        val app = context.applicationContext
        save(
            app,
            buildString {
                appendLine("التطبيق اتجمّد (freeze / ANR) · نموذج للشكل")
                appendLine(facts(app))
                appendLine("الشاشة: محرر 3D")
                appendLine("المدة: 5.4 ثانية")
                appendLine()
                appendLine("مفيش تفاصيل زيادة: ده تجميد في الخيط الرئيسي، مش عطل.")
            }
        )
    }

    @Synchronized
    private fun save(app: Context, text: String) {
        runCatching { file(app).writeText(text) }
    }
}
