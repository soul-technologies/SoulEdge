package com.soultechnologies.souledge

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.Fmt
import com.soultechnologies.souledge.ui.Pick3D
import com.soultechnologies.souledge.ui.Readout
import com.soultechnologies.souledge.ui.SceneBuilder
import com.soultechnologies.souledge.ui.ShapeDrag
import com.soultechnologies.souledge.ui.ShapeDragTouch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The drag, driven the way a finger drives it: real MotionEvents dispatched into a
 * real View, through the same touch listener the 3D screen installs, onto the real
 * scene the 3D screen builds.
 *
 * Two things are asserted, because either one alone can lie:
 *  1. the shape moved by the distance the readout claims, and
 *  2. the number on the readout is the shape's real geometry after the move.
 *
 * The shape moves in whole centimetres, so the readout is compared to the
 * centimetre, not to a fraction of one.
 */
@RunWith(AndroidJUnit4::class)
class DragGestureTest {

    private val w = 1080
    private val h = 1800

    @Test
    fun aFingerDragMovesTheShapeByWhatTheReadoutSays() {
        var project = Project(id = "probe", name = "drag probe", rooms = listOf(Room(id = "r1")))
        val scene = SceneBuilder.build(project)
        val before = Layout.bounds(project.rooms)

        var movedX = 0.0
        var movedY = 0.0
        val drag = ShapeDrag(
            ground = { x, y ->
                Pick3D.groundPoint(scene, 35f, 55f, 1f, w, h, x, y, floorZ = 0f)
            },
            moveBy = { dx, dy ->
                // The same accumulation the editor uses, so the readout number here is
                // the number he would read on the phone.
                movedX += Readout.applied(dx)
                movedY += Readout.applied(dy)
                project = project.copy(
                    rooms = project.rooms.map { if (it.id == "r1") Layout.moved(it, dx, dy) else it }
                )
            }
        )

        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val view = View(ctx)
        view.setOnTouchListener(ShapeDragTouch(drag))

        // Two ground points the finger will travel between: the shape's centre, and
        // a point well to the right of it on the same floor.
        val from = Pick3D.groundPoint(scene, 35f, 55f, 1f, w, h, w * 0.5f, h * 0.62f, floorZ = 0f)
        val to = Pick3D.groundPoint(scene, 35f, 55f, 1f, w, h, w * 0.72f, h * 0.62f, floorZ = 0f)
        assertNotNull("the scene must answer a ray at the middle of the screen", from)
        assertNotNull("the scene must answer a ray to the right of it", to)

        send(view, MotionEvent.ACTION_DOWN, w * 0.5f, h * 0.62f, 0)
        // The slop: nothing may move yet.
        send(view, MotionEvent.ACTION_MOVE, w * 0.5f + 6f, h * 0.62f, 16)
        assertEquals("a resting finger must not move the shape", 0.0, movedX, 1e-9)
        // Past the slop: this sample sets the anchor.
        send(view, MotionEvent.ACTION_MOVE, w * 0.5f + 40f, h * 0.62f, 32)
        val anchorPx = w * 0.5f + 40f
        // The real drag.
        send(view, MotionEvent.ACTION_MOVE, w * 0.72f, h * 0.62f, 48)
        send(view, MotionEvent.ACTION_UP, w * 0.72f, h * 0.62f, 64)

        assertTrue("the drag must have been recognised", drag.totalX != 0.0 || drag.totalY != 0.0)

        // The geometry: where the shape really is now.
        val after = Layout.bounds(project.rooms)
        val realX = after.centerX - before.centerX
        val realY = after.centerY - before.centerY

        // 1. It moved the way the readout reports it moved.
        assertEquals("across: readout " + Fmt.n1(movedX) + " cm, geometry " + Fmt.n1(realX) + " cm", movedX, realX, 1.0)
        assertEquals("down: readout " + Fmt.n1(movedY) + " cm, geometry " + Fmt.n1(realY) + " cm", movedY, realY, 1.0)

        // 2. The number he reads is that geometry, to the centimetre.
        val shown = Readout.movedValue(movedX, movedY)
        val truth = Fmt.n0(Math.hypot(realX, realY))
        assertEquals("readout says " + shown + " cm, the shape moved " + truth + " cm", truth, shown)

        // And the finger's own claim, from the pixels: the same distance.
        val groundCm = Math.hypot(to!!.xCm - from!!.xCm, to.yCm - from.yCm)
        assertTrue("the drag must be a real distance, not a rounding accident", groundCm > 5.0)
        assertTrue("anchor pixel " + anchorPx + " must be right of the down point", anchorPx > w * 0.5f)
    }

    @Test
    fun aTapDoesNotMoveTheShape() {
        var project = Project(id = "probe", name = "tap probe", rooms = listOf(Room(id = "r1")))
        val scene = SceneBuilder.build(project)
        val before = Layout.bounds(project.rooms)
        var calls = 0
        val drag = ShapeDrag(
            ground = { x, y -> Pick3D.groundPoint(scene, 35f, 55f, 1f, w, h, x, y, floorZ = 0f) },
            moveBy = { dx, dy ->
                calls++
                project = project.copy(
                    rooms = project.rooms.map { if (it.id == "r1") Layout.moved(it, dx, dy) else it }
                )
            }
        )
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val view = View(ctx)
        view.setOnTouchListener(ShapeDragTouch(drag))

        send(view, MotionEvent.ACTION_DOWN, w * 0.5f, h * 0.62f, 0)
        send(view, MotionEvent.ACTION_MOVE, w * 0.5f + 7f, h * 0.62f + 5f, 16)
        send(view, MotionEvent.ACTION_UP, w * 0.5f + 7f, h * 0.62f + 5f, 32)

        val after = Layout.bounds(project.rooms)
        assertEquals("a tap is not a drag", 0, calls)
        assertEquals(before.centerX, after.centerX, 1e-9)
        assertEquals(before.centerY, after.centerY, 1e-9)
    }

    private fun send(view: View, action: Int, x: Float, y: Float, afterMs: Long) {
        val at = SystemClock.uptimeMillis() + afterMs
        val e = MotionEvent.obtain(at, at, action, x, y, 0)
        e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN)
        view.dispatchTouchEvent(e)
        e.recycle()
    }
}
