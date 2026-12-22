package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Geometry
import com.soultechnologies.souledge.core.Pt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Typing a number must land exactly, and must never open the shape.
 */
class GeometryTypingTest {

    private val square = listOf(Pt(0.0, 0.0), Pt(400.0, 0.0), Pt(400.0, 300.0), Pt(0.0, 300.0))

    private fun closed(points: List<Pt>): Boolean = points.size >= 3

    @Test
    fun aTypedSideLandsExactly() {
        val out = Geometry.withSideLength(square, 0, 500.0)
        assertEquals(500.0, Geometry.sideLength(out, 0), 1e-9)
        // It grew both ways from its own middle at 200: 50 out each side.
        assertEquals(-50.0, out[0].xCm, 1e-9)
        assertEquals(450.0, out[1].xCm, 1e-9)
        assertEquals(0.0, out[0].yCm, 1e-9)
    }

    @Test
    fun aTypedSideKeepsTheShapeClosed() {
        val out = Geometry.withSideLength(square, 0, 500.0)
        assertTrue(closed(out))
        // Every side still has a length: nothing collapsed to a point.
        for (i in out.indices) assertTrue(Geometry.sideLength(out, i) > 1.0)
        // The two neighbours took the difference, and the far side is untouched.
        assertEquals(Math.hypot(50.0, 300.0), Geometry.sideLength(out, 1), 1e-9)
        assertEquals(400.0, Geometry.sideLength(out, 2), 1e-9)
        assertEquals(Math.hypot(50.0, 300.0), Geometry.sideLength(out, 3), 1e-9)
    }

    @Test
    fun aTypedAngleLandsExactlyAndKeepsEveryLength() {
        val out = Geometry.withAngleAt(square, 1, 120.0)
        assertEquals(120.0, Geometry.angleAt(out, 1), 1e-6)
        // Every side keeps its length except the one that closes the shape, which
        // takes up the turn - that is how the outline stays closed.
        for (i in 0 until square.size - 1) {
            assertEquals(Geometry.sideLength(square, i), Geometry.sideLength(out, i), 1e-6)
        }
        for (i in out.indices) assertTrue(Geometry.sideLength(out, i) > 1.0)
    }

    @Test
    fun typingAnAngleOnAHandEditedOutlineStillClosesIt() {
        val bent = listOf(Pt(0.0, 0.0), Pt(300.0, 0.0), Pt(420.0, 180.0), Pt(120.0, 260.0))
        val out = Geometry.withAngleAt(bent, 2, 90.0)
        assertEquals(90.0, Geometry.angleAt(out, 2), 1e-6)
        for (i in 0 until bent.size - 1) {
            assertEquals(Geometry.sideLength(bent, i), Geometry.sideLength(out, i), 1e-6)
        }
        for (i in out.indices) assertTrue(Geometry.sideLength(out, i) > 1.0)
        // And the takeoff reads the new shape, not the old one.
        assertTrue(Calc.polyAreaM2(out) > 0.0)
    }

    @Test
    fun anArcSpanAndRadiusAgree() {
        val span = Geometry.arcSpanCm(200.0, 90.0)
        assertEquals(2.0 * 200.0 * Math.sin(Math.toRadians(45.0)), span, 1e-9)
        assertEquals(200.0, Geometry.radiusForSpan(span, 90.0), 1e-9)
    }

    @Test
    fun anArcBulgeIsTheSagitta() {
        // A quarter of a 2 m radius arc stands out by r(1 - cos 45).
        val bulge = Geometry.arcBulgeCm(200.0, 90.0)
        assertEquals(200.0 * (1.0 - Math.cos(Math.toRadians(45.0))), bulge, 1e-9)
    }
}

/** Bending a side with two fingers, and what it does to the shape. */
class BendTest {

    private val square = listOf(Pt(0.0, 0.0), Pt(400.0, 0.0), Pt(400.0, 300.0), Pt(0.0, 300.0))

    @Test
    fun bendingASideAddsOnePointAndKeepsTheEndsStill() {
        val bent = Geometry.withSideBent(square, 0, 80.0)
        assertEquals(5, bent.size)
        assertEquals(0.0, bent[0].xCm, 1e-9)
        assertEquals(400.0, bent[2].xCm, 1e-9)
        assertEquals(80.0, Geometry.bulgeOf(bent, 0), 1e-9)
    }

    @Test
    fun bendingFurtherAndBackAgainFollowsHisFingers() {
        var bent = Geometry.withSideBent(square, 0, 40.0)
        assertEquals(40.0, Geometry.bulgeOf(bent, 0), 1e-9)
        bent = Geometry.withSideBent(bent, 0, 120.0)
        assertEquals(120.0, Geometry.bulgeOf(bent, 0), 1e-9)
        // Straightening it puts the point back on the line, not a second point.
        val straight = Geometry.withSideBent(bent, 0, 0.0)
        assertEquals(5, straight.size)
        assertEquals(0.0, Geometry.bulgeOf(straight, 0), 1e-9)
    }

    @Test
    fun aBentShapeIsBilledFromItsOwnOutline() {
        val straightArea = Calc.polyAreaM2(square)
        // Bowed outward (away from the shape's inside) it adds area.
        val out = Geometry.withSideBent(square, 0, -100.0)
        assertTrue(Calc.polyAreaM2(out) > straightArea)
        // Bowed inward it takes area away, and the takeoff follows it both ways.
        val inside = Geometry.withSideBent(square, 0, 100.0)
        assertTrue(Calc.polyAreaM2(inside) < straightArea)
    }
}
