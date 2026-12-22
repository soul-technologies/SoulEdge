package com.soultechnologies.souledge

import android.content.Intent
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * A picture of the readout while his finger is still down.
 *
 * adb cannot hold a finger on the view, so the drag that produces the picture is
 * dispatched here as real MotionEvents, and the screenshot is taken between the moves
 * and the lift - while the screen is showing a distance that is still changing. The
 * test also checks the two screenshots differ: if the readout did not change while the
 * finger was down, the picture would be a picture of nothing.
 */
@RunWith(AndroidJUnit4::class)
class MidDragShotTest {

    @Test
    fun theReadoutShowsADistanceWhileTheFingerIsStillDown() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(ctx, MainActivity::class.java)
            .putExtra("shot", "3dsel")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        // startActivitySync returns as soon as the activity exists; ActivityScenario's
        // idle-wait can sit forever on a screen that keeps drawing, which is exactly
        // what the 3D view does.
        val activity = InstrumentationRegistry.getInstrumentation().startActivitySync(intent)
        try {
            var gl: View? = null
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                gl = findGl(activity.window.decorView)
            }
            val view = gl
            assertNotNull("the 3D view must be on screen", view)
            // Let the first frame arrive before anything is measured.
            SystemClock.sleep(2500)
            val before = shot()

            val w = view!!.width.toFloat()
            val h = view.height.toFloat()
            val cx = w * 0.5f
            val cy = h * 0.55f
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                dispatch(view, MotionEvent.ACTION_DOWN, cx, cy, 0)
                dispatch(view, MotionEvent.ACTION_MOVE, cx + 20f, cy, 40)
                dispatch(view, MotionEvent.ACTION_MOVE, cx + 140f, cy + 40f, 90)
            }
            // The readout is drawn from the same frame; give Compose one beat to show it.
            SystemClock.sleep(600)
            val during = shot()
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                dispatch(view, MotionEvent.ACTION_UP, cx + 140f, cy + 40f, 140)
            }

            val dir = File(ctx.getExternalFilesDir(null), "shots").apply { mkdirs() }
            val midFile = File(dir, "middrag.png")
            FileOutputStream(midFile).use { during.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val beforeFile = File(dir, "before.png")
            FileOutputStream(beforeFile).use { before.compress(Bitmap.CompressFormat.PNG, 100, it) }

            assertTrue("the picture must be a real screen, not a blank one", midFile.length() > 20_000)
            assertTrue(
                "the screen must change while the finger is down, or the picture proves nothing",
                !samePixels(before, during)
            )
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync { activity.finish() }
        }
    }

    private fun dispatch(view: View, action: Int, x: Float, y: Float, afterMs: Long) {
        val at = SystemClock.uptimeMillis() + afterMs
        val e = MotionEvent.obtain(at, at, action, x, y, 0)
        e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN)
        view.dispatchTouchEvent(e)
        e.recycle()
    }

    private fun shot(): Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()

    /** Two screenshots differ when a decent number of pixels do. */
    private fun samePixels(a: Bitmap, b: Bitmap): Boolean {
        if (a.width != b.width || a.height != b.height) return false
        var different = 0
        var y = 0
        while (y < a.height) {
            var x = 0
            while (x < a.width) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) different++
                x += 8
            }
            y += 8
        }
        return different < 40
    }

    private fun findGl(v: View): View? {
        if (v is GLSurfaceView) return v
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val found = findGl(v.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }
}
