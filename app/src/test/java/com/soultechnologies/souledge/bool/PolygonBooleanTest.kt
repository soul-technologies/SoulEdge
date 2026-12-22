package com.soultechnologies.souledge.bool

import com.soultechnologies.souledge.core.bool.PolygonBoolean
import com.soultechnologies.souledge.core.bool.Polygon
import com.soultechnologies.souledge.core.bool.BoolOp
import com.soultechnologies.souledge.core.bool.BoolResult
import com.soultechnologies.souledge.core.bool.GeometryOverlayException
import com.soultechnologies.souledge.core.bool.Pt

/*
 * PolygonBooleanTest.kt
 *
 * Unit tests for PolygonBoolean.kt. JUnit 4, the same runner the app already uses.
 *
 * Add the same package line as PolygonBoolean.kt at the top of this file.
 *
 * Every expected number below is worked out by hand from the geometry and written in
 * the comment above the assertion, so a failure tells you which shape came out wrong.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class PolygonBooleanTest {

    // ------------------------------------------------------------------ helpers

    private fun rect(x0: Double, y0: Double, x1: Double, y1: Double): List<Pt> =
        listOf(Pt(x0, y0), Pt(x1, y0), Pt(x1, y1), Pt(x0, y1))

    private fun circle(cx: Double, cy: Double, r: Double, n: Int = 64): List<Pt> =
        (0 until n).map { i ->
            val a = 2.0 * PI * i / n
            Pt(cx + r * cos(a), cy + r * sin(a))
        }

    private fun assertArea(expected: Double, actual: Double, eps: Double = 1e-6) {
        assertEquals("area", expected, actual, eps)
    }

    private fun assertPerimeter(expected: Double, actual: Double, eps: Double = 1e-6) {
        assertEquals("perimeter", expected, actual, eps)
    }

    /** Every ring must be finite, non-repeating, and at least a triangle. */
    private fun assertWellFormed(r: BoolResult) {
        for (p in r.polygons) {
            for (ring in p.rings) {
                assertTrue("ring too short: ${ring.size}", ring.size >= 3)
                for (i in ring.indices) {
                    assertTrue("non-finite point in result", ring[i].isFinite)
                    val next = ring[(i + 1) % ring.size]
                    assertTrue(
                        "repeated consecutive point in result",
                        ring[i].distanceTo(next) > 0.0
                    )
                }
            }
        }
        assertTrue("area must not be NaN", !r.area.isNaN())
        assertTrue("perimeter must not be NaN", !r.perimeter.isNaN())
    }

    // ------------------------------------------------------------ 1. no contact

    @Test
    fun disjointSquaresGiveTwoAreas() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(20.0, 0.0, 30.0, 10.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(2, u.polygons.size)
        assertArea(200.0, u.area)          // 100 + 100
        assertPerimeter(80.0, u.perimeter) // 40 + 40
        assertWellFormed(u)

        val i = PolygonBoolean.intersection(a, b)
        assertTrue(i.isEmpty)
        assertArea(0.0, i.area)

        val d = PolygonBoolean.difference(a, b)
        assertEquals(1, d.polygons.size)
        assertArea(100.0, d.area)
        assertPerimeter(40.0, d.perimeter)
        assertWellFormed(d)
    }

    // ------------------------------------------------------- 2. partial overlap

    @Test
    fun partialOverlap() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(5.0, 5.0, 15.0, 15.0)

        // Overlap is the 5x5 square [5,10]x[5,10] = 25.
        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(175.0, u.area)          // 100 + 100 - 25
        // Outline: 10 + 5 + 5 + 10 + 10 + 5 + 5 + 10
        assertPerimeter(60.0, u.perimeter)
        assertWellFormed(u)

        val i = PolygonBoolean.intersection(a, b)
        assertEquals(1, i.polygons.size)
        assertArea(25.0, i.area)
        assertPerimeter(20.0, i.perimeter) // 5 x 5

        val d = PolygonBoolean.difference(a, b)
        assertEquals(1, d.polygons.size)
        assertArea(75.0, d.area)           // 100 - 25
        assertPerimeter(40.0, d.perimeter) // 10 + 5 + 5 + 5 + 5 + 10
        assertWellFormed(d)
    }

    // ------------------------------------------- 3. one shape entirely inside

    @Test
    fun oneShapeInsideAnotherMakesAHole() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(4.0, 4.0, 6.0, 6.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertEquals(0, u.polygons[0].holes.size)
        assertArea(100.0, u.area)
        assertPerimeter(40.0, u.perimeter)

        val i = PolygonBoolean.intersection(a, b)
        assertArea(4.0, i.area)
        assertPerimeter(8.0, i.perimeter)

        val d = PolygonBoolean.difference(a, b)
        assertEquals(1, d.polygons.size)
        assertEquals("subtracting an island must leave one hole", 1, d.polygons[0].holes.size)
        assertArea(96.0, d.area)            // 100 - 4
        assertPerimeter(48.0, d.perimeter)  // 40 outside + 8 around the hole
        assertWellFormed(d)

        // Orientation contract: outline counter-clockwise, hole clockwise.
        assertTrue(PolygonBoolean.signedArea(d.polygons[0].outer) > 0.0)
        assertTrue(PolygonBoolean.signedArea(d.polygons[0].holes[0]) < 0.0)
    }

    // ------------------------------------------------ 4. touching along an edge

    @Test
    fun touchingAlongAnEdge() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(10.0, 0.0, 20.0, 10.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals("shared edge must merge into one area", 1, u.polygons.size)
        assertArea(200.0, u.area)
        assertPerimeter(60.0, u.perimeter) // 20 x 10 rectangle
        assertWellFormed(u)

        assertTrue("touching is not overlapping", PolygonBoolean.intersection(a, b).isEmpty)

        val d = PolygonBoolean.difference(a, b)
        assertArea(100.0, d.area)
        assertPerimeter(40.0, d.perimeter)
    }

    @Test
    fun touchingAtOneCorner() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(10.0, 10.0, 20.0, 20.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals("a corner touch must not fuse the outlines", 2, u.polygons.size)
        assertArea(200.0, u.area)
        assertPerimeter(80.0, u.perimeter)
        assertWellFormed(u)

        assertTrue(PolygonBoolean.intersection(a, b).isEmpty)
        assertArea(100.0, PolygonBoolean.difference(a, b).area)
    }

    // -------------------------------------- 5. subtraction leaving an island

    @Test
    fun subtractingARingLeavesAFrameAndAnIsland() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        // A ring: outer 8x8, hole 4x4, so the ring itself has area 64 - 16 = 48.
        val ring = Polygon(rect(1.0, 1.0, 9.0, 9.0), listOf(rect(3.0, 3.0, 7.0, 7.0)))

        val d = PolygonBoolean.difference(Polygon(a), ring)
        assertEquals("frame plus island", 2, d.polygons.size)
        // 100 - 48 = 52: a 10x10 frame with an 8x8 hole (36) plus the 4x4 island (16).
        assertArea(52.0, d.area)
        // 40 + 32 (frame) + 16 (island)
        assertPerimeter(88.0, d.perimeter)
        assertWellFormed(d)

        val frame = d.polygons.first { it.holes.isNotEmpty() }
        assertEquals(1, frame.holes.size)
        assertArea(36.0, PolygonBoolean.area(frame)) // 100 - 64
        val island = d.polygons.first { it.holes.isEmpty() }
        assertArea(16.0, PolygonBoolean.area(island))

        // The ring on its own, clipped to the square, is the ring.
        val i = PolygonBoolean.intersection(Polygon(a), ring)
        assertEquals(1, i.polygons.size)
        assertEquals(1, i.polygons[0].holes.size)
        assertArea(48.0, i.area)
        assertPerimeter(48.0, i.perimeter) // 32 + 16

        // The ring sits inside the square, so the union is just the square.
        val u = PolygonBoolean.union(Polygon(a), ring)
        assertEquals(1, u.polygons.size)
        assertEquals(0, u.polygons[0].holes.size)
        assertArea(100.0, u.area)
    }

    // ------------------------------------------- 6. subtraction cutting in two

    @Test
    fun subtractingABarSplitsIntoTwoAreas() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val bar = rect(4.0, -5.0, 6.0, 15.0)

        val d = PolygonBoolean.difference(a, bar)
        assertEquals(2, d.polygons.size)
        assertArea(80.0, d.area)           // 100 - 2x10
        assertPerimeter(56.0, d.perimeter) // two 4x10 rectangles: 28 each
        assertWellFormed(d)

        val u = PolygonBoolean.union(a, bar)
        assertEquals(1, u.polygons.size)
        assertArea(120.0, u.area)          // 100 + 40 - 20
        assertPerimeter(60.0, u.perimeter) // 4+5+2+5+4+10+4+5+2+5+4+10
        assertWellFormed(u)

        val i = PolygonBoolean.intersection(a, bar)
        assertArea(20.0, i.area)
        assertPerimeter(24.0, i.perimeter) // 2 x 10
    }

    // ------------------------------- 7. NAIVE FAILS: shared, partly overlapping edge

    /**
     * B's left edge lies along part of A's right edge, and B's top edge lies along part
     * of A's top edge. A vertex-only intersection test finds no crossing here, so a
     * naive implementation either returns A unchanged or leaves a doubled edge.
     */
    @Test
    fun sharedPartialEdges() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(5.0, 5.0, 10.0, 15.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(125.0, u.area)          // 100 + 50 - 25
        assertPerimeter(50.0, u.perimeter) // 10 + 15 + 5 + 5 + 5 + 10
        assertWellFormed(u)

        val i = PolygonBoolean.intersection(a, b)
        assertArea(25.0, i.area)
        assertPerimeter(20.0, i.perimeter)

        val d = PolygonBoolean.difference(a, b)
        assertArea(75.0, d.area)
        assertPerimeter(40.0, d.perimeter) // 10 + 5 + 5 + 5 + 5 + 10
        assertWellFormed(d)
    }

    // ------------------------- 8. NAIVE FAILS: vertex sitting exactly on an edge

    /**
     * B's bottom two corners sit exactly on the middle of A's top edge: two T-junctions
     * and no edge crossing at all. This is the classic case where a naive implementation
     * leaves a dangling vertex and computes the wrong outline length.
     */
    @Test
    fun vertexOnEdgeTJunction() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(2.0, 10.0, 8.0, 16.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(136.0, u.area)          // 100 + 36
        assertPerimeter(52.0, u.perimeter) // 40 + 24 - 2x6 of shared edge
        assertWellFormed(u)

        assertTrue(PolygonBoolean.intersection(a, b).isEmpty)

        val d = PolygonBoolean.difference(a, b)
        assertArea(100.0, d.area)
        assertPerimeter(40.0, d.perimeter)
    }

    // -------------------- 9. NAIVE FAILS: whole edge shared, both corners coincide

    @Test
    fun wholeEdgeSharedWithCoincidentCorners() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(0.0, 10.0, 10.0, 20.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(200.0, u.area)
        assertPerimeter(60.0, u.perimeter) // 10 x 20
        assertWellFormed(u)

        assertTrue(PolygonBoolean.intersection(a, b).isEmpty)
        assertArea(100.0, PolygonBoolean.difference(a, b).area)
    }

    // ------------------------------- 10. NAIVE FAILS: identical and near-identical

    @Test
    fun identicalShapes() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(0.0, 0.0, 10.0, 10.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(100.0, u.area)
        assertPerimeter(40.0, u.perimeter)

        val i = PolygonBoolean.intersection(a, b)
        assertEquals(1, i.polygons.size)
        assertArea(100.0, i.area)

        assertTrue("A minus A is empty", PolygonBoolean.difference(a, b).isEmpty)
    }

    @Test
    fun sameShapeWithExtraVerticesOnItsEdges() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        // Same square, but with a vertex in the middle of the bottom edge and one in the
        // middle of the right edge, so every edge pair is partly collinear.
        val b = listOf(
            Pt(0.0, 0.0), Pt(5.0, 0.0), Pt(10.0, 0.0), Pt(10.0, 5.0), Pt(10.0, 10.0), Pt(0.0, 10.0)
        )

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(100.0, u.area)
        assertPerimeter(40.0, u.perimeter)
        assertWellFormed(u)

        val i = PolygonBoolean.intersection(a, b)
        assertArea(100.0, i.area)
        assertTrue(PolygonBoolean.difference(a, b).isEmpty)
    }

    // ------------------------------- 11. NAIVE FAILS: almost-touching geometry

    /**
     * B overlaps A by a strip 1e-7 cm tall: far below what a fingertip can draw, but far
     * above the working tolerance. The union must still be right, and the hairline
     * overlap must not be reported as a real area.
     */
    @Test
    fun almostTouchingEdges() {
        val eps = 1e-7
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(2.0, 10.0 - eps, 8.0, 16.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(136.0, u.area, 1e-4)          // 100 + 36, minus a strip of 6e-7
        assertPerimeter(52.0, u.perimeter, 1e-4)
        assertWellFormed(u)

        val i = PolygonBoolean.intersection(a, b)
        assertTrue("a 6e-7 cm2 sliver must not surface as an area", i.area < 1e-5)
        assertWellFormed(i)
    }

    @Test
    fun vertexOneHairInsideAnotherShape() {
        val eps = 1e-7
        val a = rect(0.0, 0.0, 10.0, 10.0)
        // Apex of the triangle is eps below A's top edge: just inside, just barely.
        val b = listOf(Pt(5.0, 10.0 - eps), Pt(9.0, 14.0), Pt(1.0, 14.0))
        val bArea = 16.0 // base 8, height 4

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(100.0 + bArea, u.area, 1e-4)
        assertWellFormed(u)

        val d = PolygonBoolean.difference(a, b)
        assertArea(100.0, d.area, 1e-4)
        assertWellFormed(d)
    }

    // ------------------------------------------------------------- 12. round trip

    @Test
    fun unionThenSubtractGivesTheOriginalDifference() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(5.0, 5.0, 15.0, 15.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        assertArea(175.0, u.area)

        val back = PolygonBoolean.difference(u.polygons[0], Polygon(b))
        assertEquals("union then subtract B must leave A minus B", 1, back.polygons.size)
        assertArea(75.0, back.area)
        assertPerimeter(40.0, back.perimeter)

        val direct = PolygonBoolean.difference(a, b)
        assertEquals(direct.area, back.area, 1e-9)
        assertEquals(direct.perimeter, back.perimeter, 1e-9)
    }

    // ------------------------------------------------------------ 13. polylines

    @Test
    fun circleGivenAsAPolyline() {
        val disc = circle(0.0, 0.0, 5.0, 64)
        val discArea = abs(PolygonBoolean.signedArea(disc))

        // Fully inside a big square: nothing changes.
        val big = rect(-10.0, -10.0, 10.0, 10.0)
        val i1 = PolygonBoolean.intersection(disc, big)
        assertEquals(1, i1.polygons.size)
        assertArea(discArea, i1.area, 1e-6)

        val u1 = PolygonBoolean.union(disc, big)
        assertEquals(1, u1.polygons.size)
        assertArea(400.0, u1.area, 1e-6)
        assertPerimeter(80.0, u1.perimeter, 1e-6)

        // The square's left edge cuts the disc in half through the centre.
        val half = rect(0.0, -10.0, 10.0, 10.0)
        val i2 = PolygonBoolean.intersection(disc, half)
        assertArea(discArea / 2.0, i2.area, discArea * 1e-4)
        assertWellFormed(i2)

        // Cutting the disc with the half-plane x >= 0 leaves exactly half of it,
        // because the 64-gon is symmetric about the y axis.
        val d2 = PolygonBoolean.difference(disc, rect(0.0, -10.0, 6.0, 10.0))
        assertTrue(d2.area > 0.0)
        assertArea(discArea / 2.0, d2.area, discArea * 1e-3)
        assertWellFormed(d2)
    }

    // ------------------------------------------------------- 14. winding order

    @Test
    fun windingOrderOfTheCallerDoesNotMatter() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val bCcw = rect(5.0, 5.0, 15.0, 15.0)
        val bCw = bCcw.reversed()

        val uCcw = PolygonBoolean.union(a, bCcw)
        val uCw = PolygonBoolean.union(a, bCw)
        assertArea(uCcw.area, uCw.area, 1e-9)
        assertPerimeter(uCcw.perimeter, uCw.perimeter, 1e-9)

        val dCcw = PolygonBoolean.difference(a, bCcw)
        val dCw = PolygonBoolean.difference(a, bCw)
        assertArea(dCcw.area, dCw.area, 1e-9)

        val iCcw = PolygonBoolean.intersection(a, bCcw)
        val iCw = PolygonBoolean.intersection(a, bCw)
        assertArea(iCcw.area, iCw.area, 1e-9)
        assertArea(25.0, iCw.area)
    }

    // -------------------------------------------------------- 15. many pieces

    @Test
    fun subtractingACrossLeavesFourAreas() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val hBar = Polygon(rect(0.0, 4.0, 10.0, 6.0))
        val vBar = Polygon(rect(4.0, 0.0, 6.0, 10.0))

        val cross = PolygonBoolean.unionAll(listOf(hBar, vBar))
        assertEquals(1, cross.polygons.size)
        assertArea(36.0, cross.area) // 20 + 20 - 4
        assertWellFormed(cross)

        val d = PolygonBoolean.difference(a, cross.polygons[0])
        assertEquals(4, d.polygons.size)
        assertArea(64.0, d.area)           // four 4x4 squares
        assertPerimeter(64.0, d.perimeter) // 16 each
        assertWellFormed(d)
        for (p in d.polygons) {
            assertEquals(0, p.holes.size)
            assertArea(16.0, PolygonBoolean.area(p))
        }
    }

    @Test
    fun unionAllOfManyShapes() {
        val shapes = listOf(
            Polygon(rect(0.0, 0.0, 10.0, 10.0)),
            Polygon(rect(20.0, 0.0, 30.0, 10.0)),
            Polygon(rect(40.0, 0.0, 50.0, 10.0))
        )
        val u = PolygonBoolean.unionAll(shapes)
        assertEquals(3, u.polygons.size)
        assertArea(300.0, u.area)
        assertPerimeter(120.0, u.perimeter)

        // Overlapping neighbours collapse into one.
        val touching = listOf(
            Polygon(rect(0.0, 0.0, 10.0, 10.0)),
            Polygon(rect(5.0, 0.0, 15.0, 10.0))
        )
        val u2 = PolygonBoolean.unionAll(touching)
        assertEquals(1, u2.polygons.size)
        assertArea(150.0, u2.area)
        assertPerimeter(50.0, u2.perimeter) // 15 x 10
    }

    // ------------------------------------------------------- 16. containment

    @Test
    fun smallShapeCompletelyCovered() {
        val small = rect(2.0, 2.0, 4.0, 4.0)
        val big = rect(0.0, 0.0, 10.0, 10.0)

        val i = PolygonBoolean.intersection(small, big)
        assertArea(4.0, i.area)
        assertPerimeter(8.0, i.perimeter)

        assertTrue(PolygonBoolean.difference(small, big).isEmpty)

        val d = PolygonBoolean.difference(big, small)
        assertEquals(1, d.polygons.size)
        assertEquals(1, d.polygons[0].holes.size)
        assertArea(96.0, d.area)

        val u = PolygonBoolean.union(small, big)
        assertArea(100.0, u.area)
    }

    @Test
    fun subtractionIsNotCommutative() {
        val a = rect(0.0, 0.0, 10.0, 10.0)
        val b = rect(2.0, 2.0, 4.0, 4.0)
        assertArea(96.0, PolygonBoolean.difference(a, b).area)
        assertTrue(PolygonBoolean.difference(b, a).isEmpty)
    }

    // ------------------------------------------------------- 17. awkward input

    @Test
    fun degenerateInputDoesNotCrash() {
        val a = rect(0.0, 0.0, 10.0, 10.0)

        // Empty polygon.
        assertArea(100.0, PolygonBoolean.union(Polygon(emptyList()), Polygon(a)).area)
        assertTrue(PolygonBoolean.intersection(Polygon(emptyList()), Polygon(a)).isEmpty)
        assertArea(100.0, PolygonBoolean.difference(Polygon(a), Polygon(emptyList())).area)

        // Two points: no area.
        val line = Polygon(listOf(Pt(0.0, 0.0), Pt(10.0, 10.0)))
        assertArea(100.0, PolygonBoolean.union(line, Polygon(a)).area)

        // All points collinear: no area.
        val collinear = Polygon(listOf(Pt(0.0, 0.0), Pt(5.0, 0.0), Pt(10.0, 0.0), Pt(2.0, 0.0)))
        assertArea(100.0, PolygonBoolean.union(collinear, Polygon(a)).area)

        // Repeated points, and a closing point repeated at the end.
        val messy = listOf(
            Pt(0.0, 0.0), Pt(0.0, 0.0), Pt(10.0, 0.0), Pt(10.0, 10.0), Pt(10.0, 10.0),
            Pt(0.0, 10.0), Pt(0.0, 0.0)
        )
        val u = PolygonBoolean.union(messy, rect(20.0, 0.0, 30.0, 10.0))
        assertEquals(2, u.polygons.size)
        assertArea(200.0, u.area)
        assertWellFormed(u)
    }

    @Test
    fun worksAtRealRoomScale() {
        // A 10 m x 10 m ceiling at 1 cm resolution, with a 5 cm overlap band.
        val a = rect(0.0, 0.0, 1000.0, 1000.0)
        val b = rect(995.0, 995.0, 1500.0, 1500.0)

        val u = PolygonBoolean.union(a, b)
        assertEquals(1, u.polygons.size)
        // Snap rounding moves each vertex by at most tau = 1.5e-6 cm, so a 12 m2 area
        // can move by about 1e-3 cm2. That is the documented tolerance, not drift.
        assertArea(1_000_000.0 + 505.0 * 505.0 - 25.0, u.area, 1e-2)
        assertWellFormed(u)

        val i = PolygonBoolean.intersection(a, b)
        assertArea(25.0, i.area, 1e-2)
        assertPerimeter(20.0, i.perimeter, 1e-4)

        val d = PolygonBoolean.difference(a, b)
        assertArea(1_000_000.0 - 25.0, d.area, 1e-2)
    }

    @Test
    fun pointInsideUsesHoles() {
        val ring = Polygon(rect(0.0, 0.0, 10.0, 10.0), listOf(rect(4.0, 4.0, 6.0, 6.0)))
        assertTrue(PolygonBoolean.contains(ring, Pt(1.0, 1.0)))
        assertFalse(PolygonBoolean.contains(ring, Pt(5.0, 5.0)))
        assertFalse(PolygonBoolean.contains(ring, Pt(20.0, 20.0)))
    }

    // -------------------------------------- 18. randomised cross-check

    /**
     * Independent check of the whole engine: for random polygon pairs, compare the
     * claimed result against the truth defined by the input polygons themselves.
     *
     * Two things are checked per case:
     *   - the area identities  U + I = A + B  and  (A-B) + I = A  hold;
     *   - a point is in the result exactly when the operation says it should be,
     *     tested by sampling random points and asking the input polygons directly.
     *
     * Coordinates are snapped to a 0.5 cm grid, so random cases constantly produce
     * shared vertices, collinear edges and vertices sitting on other edges - the exact
     * situations that break naive implementations.
     */
    @Test
    fun randomisedCrossCheckAgainstSampling() {
        val rnd = kotlin.random.Random(20261222)
        var cases = 0
        var worstIdentity = 0.0
        var totalMismatch = 0
        var totalSamples = 0

        repeat(200) {
            val a = randomSimplePolygon(rnd)
            val b = randomSimplePolygon(rnd)
            if (a.size < 3 || b.size < 3) return@repeat
            val pa = Polygon(a)
            val pb = Polygon(b)
            val areaA = abs(PolygonBoolean.signedArea(a))
            val areaB = abs(PolygonBoolean.signedArea(b))
            if (areaA < 1.0 || areaB < 1.0) return@repeat

            val u = PolygonBoolean.union(pa, pb)
            val i = PolygonBoolean.intersection(pa, pb)
            val d = PolygonBoolean.difference(pa, pb)

            assertWellFormed(u)
            assertWellFormed(i)
            assertWellFormed(d)

            val tol = 1e-6 * (areaA + areaB + 1.0)
            val e1 = abs(u.area + i.area - areaA - areaB)
            val e2 = abs(d.area + i.area - areaA)
            worstIdentity = maxOf(worstIdentity, e1, e2)
            assertTrue("union+intersection != a+b: $e1", e1 < tol)
            assertTrue("difference+intersection != a: $e2", e2 < tol)

            // Sampling cross-check, on the union and the difference.
            val box = bounds(listOf(a, b))
            for (op in listOf(BoolOp.UNION, BoolOp.DIFFERENCE)) {
                val r = if (op == BoolOp.UNION) u else d
                for (s in 0 until 400) {
                    val p = Pt(
                        box[0] + rnd.nextDouble() * (box[2] - box[0]),
                        box[1] + rnd.nextDouble() * (box[3] - box[1])
                    )
                    val inA = PolygonBoolean.contains(pa, p)
                    val inB = PolygonBoolean.contains(pb, p)
                    val expected = when (op) {
                        BoolOp.UNION -> inA || inB
                        BoolOp.DIFFERENCE -> inA && !inB
                        else -> inA && inB
                    }
                    val actual = r.polygons.any { PolygonBoolean.contains(it, p) }
                    if (expected != actual) totalMismatch++
                    totalSamples++
                }
            }
            cases++
        }

        assertTrue("too few random cases ran: $cases", cases >= 150)
        assertEquals("no sampled point may disagree with the result region", 0, totalMismatch)
        assertTrue("area identities drifted: $worstIdentity", worstIdentity < 1e-4)
    }

    private fun bounds(rings: List<List<Pt>>): DoubleArray {
        var x0 = Double.MAX_VALUE
        var y0 = Double.MAX_VALUE
        var x1 = -Double.MAX_VALUE
        var y1 = -Double.MAX_VALUE
        for (r in rings) for (p in r) {
            x0 = minOf(x0, p.x); y0 = minOf(y0, p.y)
            x1 = maxOf(x1, p.x); y1 = maxOf(y1, p.y)
        }
        return doubleArrayOf(x0, y0, x1, y1)
    }

    /** A simple polygon: random points sorted by angle around their mean, on a 0.5 grid. */
    private fun randomSimplePolygon(rnd: kotlin.random.Random): List<Pt> {
        val n = 3 + rnd.nextInt(6)
        val raw = ArrayList<Pt>()
        val cx = rnd.nextDouble() * 20.0
        val cy = rnd.nextDouble() * 20.0
        while (raw.size < n) {
            val angle = rnd.nextDouble() * 2.0 * PI
            val radius = 1.0 + rnd.nextDouble() * 8.0
            val x = Math.round((cx + radius * cos(angle)) * 2.0) / 2.0
            val y = Math.round((cy + radius * sin(angle)) * 2.0) / 2.0
            val p = Pt(x, y)
            if (raw.none { it.x == p.x && it.y == p.y }) raw.add(p)
        }
        val mx = raw.sumOf { it.x } / raw.size
        val my = raw.sumOf { it.y } / raw.size
        val sorted = raw.sortedBy { kotlin.math.atan2(it.y - my, it.x - mx) }
        return sorted
    }

    // ------------------------- 19. randomised axis-aligned rectangles on a 1 cm grid

    /**
     * The shape family the app actually draws: rectangular ceiling pieces and light
     * openings laid out on whole centimetres, so edges are constantly collinear and
     * corners constantly coincide. Checked the same way as above.
     */
    @Test
    fun randomisedRectanglesOnACentimetreGrid() {
        val rnd = kotlin.random.Random(777)
        var cases = 0
        var mismatches = 0
        var samples = 0

        repeat(300) {
            val a = rectGrid(rnd)
            val b = rectGrid(rnd)
            val c = rectGrid(rnd)
            val pa = Polygon(a)
            val pb = Polygon(b)
            val pc = Polygon(c)

            val u = PolygonBoolean.union(pa, pb)
            val i = PolygonBoolean.intersection(pa, pb)
            val d = PolygonBoolean.difference(pa, pb)
            val all = PolygonBoolean.unionAll(listOf(pa, pb, pc))

            assertWellFormed(u)
            assertWellFormed(i)
            assertWellFormed(d)
            assertWellFormed(all)

            val areaA = abs(PolygonBoolean.signedArea(a))
            val areaB = abs(PolygonBoolean.signedArea(b))
            // Snap rounding moves each vertex by at most tau/2, so areas may move by
            // about perimeter x tau (~1e-6 here). Anything bigger is a real fault.
            val tol = 1e-6 * (areaA + areaB + 1.0)
            assertTrue("U+I != A+B", abs(u.area + i.area - areaA - areaB) < tol)
            assertTrue("D+I != A", abs(d.area + i.area - areaA) < tol)

            val box = bounds(listOf(a, b, c))
            for (s in 0 until 300) {
                val p = Pt(
                    box[0] + rnd.nextDouble() * (box[2] - box[0]),
                    box[1] + rnd.nextDouble() * (box[3] - box[1])
                )
                val inA = PolygonBoolean.contains(pa, p)
                val inB = PolygonBoolean.contains(pb, p)
                val inC = PolygonBoolean.contains(pc, p)

                if (u.polygons.any { PolygonBoolean.contains(it, p) } != (inA || inB)) mismatches++
                if (d.polygons.any { PolygonBoolean.contains(it, p) } != (inA && !inB)) mismatches++
                if (i.polygons.any { PolygonBoolean.contains(it, p) } != (inA && inB)) mismatches++
                if (all.polygons.any { PolygonBoolean.contains(it, p) } != (inA || inB || inC)) {
                    mismatches++
                }
                samples++
            }
            cases++
        }

        assertTrue("too few cases: $cases", cases == 300)
        assertEquals("sampled point disagreed with the result region", 0, mismatches)
        assertTrue(samples > 0)
    }

    private fun rectGrid(rnd: kotlin.random.Random): List<Pt> {
        val x0 = rnd.nextInt(0, 18).toDouble()
        val y0 = rnd.nextInt(0, 18).toDouble()
        val w = rnd.nextInt(1, 8).toDouble()
        val h = rnd.nextInt(1, 8).toDouble()
        return rect(x0, y0, x0 + w, y0 + h)
    }

    // ------------------------------------- 20. many vertices, one pass

    @Test
    fun twoDensePolylines() {
        // Two 128-gons, overlapping: correctness and no blow-up in time.
        val a = circle(0.0, 0.0, 10.0, 128)
        val b = circle(6.0, 0.0, 10.0, 128)
        val pa = Polygon(a)
        val pb = Polygon(b)
        val areaA = abs(PolygonBoolean.signedArea(a))

        val u = PolygonBoolean.union(pa, pb)
        val i = PolygonBoolean.intersection(pa, pb)
        assertWellFormed(u)
        assertWellFormed(i)
        assertEquals(1, u.polygons.size)
        assertArea(areaA * 2.0, u.area + i.area, 1e-6)
        assertTrue(i.area > 0.0)
        assertTrue(i.area < areaA)
    }

    // -------------------------------------------------- 21. many small shapes

    @Test
    fun manySmallPiecesStayConsistent() {
        // A 10x10 square minus a grid of 25 holes: area and hole count are both exact.
        val outer = rect(0.0, 0.0, 100.0, 100.0)
        val holes = ArrayList<List<Pt>>()
        for (i in 0 until 5) for (j in 0 until 5) {
            val x = 5.0 + i * 18.0
            val y = 5.0 + j * 18.0
            holes.add(rect(x, y, x + 8.0, y + 8.0))
        }
        val punched = Polygon(outer, holes)

        // outer minus the punched sheet leaves the 25 square plugs, one area each.
        val plugs = PolygonBoolean.difference(outer, punched)
        assertEquals(25, plugs.polygons.size)
        assertArea(25 * 64.0, plugs.area, 1e-6)
        assertPerimeter(25 * 32.0, plugs.perimeter, 1e-6)
        assertWellFormed(plugs)

        val kept = PolygonBoolean.intersection(outer, punched)
        assertEquals(1, kept.polygons.size)
        assertEquals(25, kept.polygons[0].holes.size)
        assertArea(10000.0 - 25 * 64.0, kept.area, 1e-6)
        assertPerimeter(400.0 + 25 * 32.0, kept.perimeter, 1e-6)
        assertWellFormed(kept)
    }
}
