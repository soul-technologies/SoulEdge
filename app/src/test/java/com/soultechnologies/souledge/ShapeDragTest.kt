package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.ui.ShapeDrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The drag rule, proven on numbers: a resting finger moves nothing, a real drag moves
 * the shape by exactly what the readout says, and an impossible jump is dropped.
 */
class ShapeDragTest {

    /** A flat plan: one screen pixel is one centimetre, so the numbers are checkable. */
    private fun flat(x: Float, y: Float): Pt = Pt(x.toDouble(), y.toDouble())

    private class Recorder {
        var x = 0.0
        var y = 0.0
        var calls = 0
        fun add(dx: Double, dy: Double) {
            x += dx
            y += dy
            calls++
        }
    }

    @Test
    fun aRestingFingerMovesNothing() {
        val rec = Recorder()
        val drag = ShapeDrag(ground = { x, y -> flat(x, y) }, moveBy = rec::add)
        drag.down(100f, 100f)
        drag.move(104f, 103f)
        drag.move(108f, 105f)
        assertEquals(0.0, rec.x, 1e-9)
        assertEquals(0, rec.calls)
        assertFalse(drag.dragging)
    }

    @Test
    fun aRealDragMovesTheShapeByWhatTheReadoutSays() {
        val rec = Recorder()
        val drag = ShapeDrag(ground = { x, y -> flat(x, y) }, moveBy = rec::add)
        drag.down(100f, 100f)
        drag.move(120f, 100f)   // passes the slop, this is the anchor
        drag.move(170f, 140f)   // 50 across, 40 down
        // The shape moved exactly as far as the drag reports.
        assertEquals(50.0, rec.x, 1e-9)
        assertEquals(40.0, rec.y, 1e-9)
        assertEquals(rec.x, drag.totalX, 1e-9)
        assertEquals(rec.y, drag.totalY, 1e-9)
        assertTrue(drag.dragging)
    }

    @Test
    fun theNumberShownIsTheGeometryAfterTheMove() {
        val rec = Recorder()
        val drag = ShapeDrag(ground = { x, y -> flat(x, y) }, moveBy = rec::add)
        drag.down(0f, 0f)
        drag.move(20f, 0f)
        drag.move(120f, 30f)
        drag.move(220f, 130f)
        // The anchor is where the slop ended, so the shape travels from there:
        // 220-20 across and 130-0 down. The readout's distance is that true travel.
        val seen = "moved to x=" + rec.x + " y=" + rec.y + " in " + rec.calls + " steps"
        assertEquals(seen, 200.0, rec.x, 1e-9)
        assertEquals(seen, 130.0, rec.y, 1e-9)
        assertEquals(seen, Math.hypot(200.0, 130.0), Math.hypot(rec.x, rec.y), 1e-9)
        assertEquals(seen, rec.x, drag.totalX, 1e-9)
        assertEquals(seen, rec.y, drag.totalY, 1e-9)
    }

    @Test
    fun oneImpossibleJumpIsDroppedNotApplied() {
        var jumpy = false
        val rec = Recorder()
        val drag = ShapeDrag(
            ground = { x, y -> if (jumpy) Pt(x * 1_000_000.0, y * 1_000_000.0) else Pt(x.toDouble(), y.toDouble()) },
            moveBy = rec::add
        )
        drag.down(0f, 0f)
        drag.move(20f, 0f)
        drag.move(60f, 0f)
        assertEquals(40.0, rec.x, 1e-9)
        // The next sample comes back from a ray that met the floor miles away.
        jumpy = true
        drag.move(60f, 0f)
        assertEquals(40.0, rec.x, 1e-9)
        // And when the ray is sane again, the drag carries on from where it was.
        jumpy = false
        drag.move(100f, 0f)
        assertEquals(80.0, rec.x, 1e-9)
    }

    @Test
    fun liftingTheFingerEndsTheDragAndTheNextOneStartsClean() {
        val rec = Recorder()
        val drag = ShapeDrag(ground = { x, y -> flat(x, y) }, moveBy = rec::add)
        drag.down(0f, 0f)
        drag.move(20f, 0f)
        drag.move(60f, 0f)
        drag.up()
        assertFalse(drag.dragging)
        drag.down(500f, 500f)
        drag.move(520f, 500f)
        drag.move(540f, 500f)
        assertEquals(40.0 + 20.0, rec.x, 1e-9)
    }
}
