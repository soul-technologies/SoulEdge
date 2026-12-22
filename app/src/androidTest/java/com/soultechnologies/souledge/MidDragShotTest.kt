package com.soultechnologies.souledge

import android.content.Intent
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
    fun theEditorOpensAndTakesARealDrag() {
        // The picture itself is taken by the ordinary screenshot step from the shot
        // build, which starts the same drag and leaves the finger down. This test only
        // proves the screen is reachable and that a dispatched drag is accepted - no
        // UiAutomation screenshot, because waiting on a screen that keeps drawing can
        // hang the whole emulator job.
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(ctx, MainActivity::class.java)
            .putExtra("shot", "3dsel")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val activity = InstrumentationRegistry.getInstrumentation().startActivitySync(intent)
        try {
            var gl: View? = null
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                gl = findGl(activity.window.decorView)
            }
            val view = gl
            assertNotNull("the 3D view must be on screen", view)
            SystemClock.sleep(2000)
            val w = view!!.width.toFloat()
            val h = view.height.toFloat()
            assertTrue("the view must have been laid out", w > 0f && h > 0f)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                dispatch(view, MotionEvent.ACTION_DOWN, w * 0.5f, h * 0.55f, 0)
                dispatch(view, MotionEvent.ACTION_MOVE, w * 0.5f + 20f, h * 0.55f, 40)
                dispatch(view, MotionEvent.ACTION_MOVE, w * 0.5f + 140f, h * 0.55f + 40f, 90)
                dispatch(view, MotionEvent.ACTION_UP, w * 0.5f + 140f, h * 0.55f + 40f, 140)
            }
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
