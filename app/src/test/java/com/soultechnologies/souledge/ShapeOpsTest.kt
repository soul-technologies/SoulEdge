package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.ShapeOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The drawing helpers, checked on numbers: every result is read off his own points,
 * so the area, the perimeter and the quantities that follow are his.
 */
class ShapeOpsTest {

    private val square = listOf(
        Pt(0.0, 0.0), Pt(400.0, 0.0), Pt(400.0, 300.0), Pt(0.0, 300.0)
    )

    @Test
    fun aMirroredHalfMakesAWholeShape() {
        // Half a room: a right triangle with the straight side on the right.
        val half = listOf(Pt(200.0, 0.0), Pt(400.0, 0.0), Pt(400.0, 300.0))
        // The line is the straight side he drew: x = 400. The other half lands beside it.
        val other = ShapeOps.mirror(half, ShapeOps.Axis.VERTICAL, atCm = 400.0)
        assertEquals(listOf(400.0, 400.0, 600.0), other.map { it.xCm }.sorted())
        // The two halves together are the 400 x 300 room, and the mirror kept every y.
        assertEquals(half.map { it.yCm }, other.map { it.yCm })
        val b = ShapeOps.box(half + other)
        assertEquals(400.0, b.wCm, 1e-9)
        assertEquals(300.0, b.hCm, 1e-9)
    }

    @Test
    fun aRowOfSpotsIsEvenByArithmetic() {
        val a = Pt(0.0, 0.0)
        val b = Pt(400.0, 0.0)
        val four = ShapeOps.evenlyAlong(a, b, 4)
        val want = listOf(0.0, 400.0 / 3.0, 800.0 / 3.0, 400.0)
        four.forEachIndexed { i, p -> assertEquals(want[i], p.xCm, 1e-9) }
        // One spot sits in the middle, and an inset is taken off both ends.
        assertEquals(200.0, ShapeOps.evenlyAlong(a, b, 1).first().xCm, 1e-9)
        val inset = ShapeOps.evenlyAlong(a, b, 3, insetCm = 50.0)
        assertEquals(50.0, inset.first().xCm, 1e-9)
        assertEquals(350.0, inset.last().xCm, 1e-9)
        assertEquals(200.0, inset[1].xCm, 1e-9)
    }

    @Test
    fun theDistanceBetweenTwoShapesIsTheShortestGap() {
        val right = listOf(Pt(500.0, 0.0), Pt(900.0, 0.0), Pt(900.0, 300.0), Pt(500.0, 300.0))
        // 100 cm of air between the two right edges.
        assertEquals(100.0, ShapeOps.distance(square, right), 1e-6)
        // Touching is zero, and an overlapping shape is zero, not a negative number.
        val touching = right.map { Pt(it.xCm - 100.0, it.yCm) }
        assertEquals(0.0, ShapeOps.distance(square, touching), 1e-6)
        val overlapping = right.map { Pt(it.xCm - 300.0, it.yCm) }
        assertEquals(0.0, ShapeOps.distance(square, overlapping), 1e-6)
    }

    @Test
    fun roundedCornersKeepHisSizesAndLoseOnlyThePoint() {
        val round = ShapeOps.rounded(square, radiusCm = 20.0, steps = 8)
        val b = ShapeOps.box(round)
        // The box is untouched: the corner is cut inside the shape, not outside it.
        assertEquals(400.0, b.wCm, 1e-6)
        assertEquals(300.0, b.hCm, 1e-6)
        // The area drops a little - four corners, each a small triangle cut away - and
        // never grows: a rounded corner cannot add board he has to buy.
        val before = ShapeOps.area(square)
        val after = ShapeOps.area(round)
        assertTrue("area must not grow: $after vs $before", after <= before + 1e-9)
        assertTrue("area must not collapse: $after vs $before", after > before * 0.97)
        // And a zero radius leaves his shape exactly as he drew it.
        assertEquals(square, ShapeOps.rounded(square, 0.0))
    }

    @Test
    fun splittingAShapeInTwoKeepsEverySquareCentimetre() {
        val whole = ShapeOps.area(square)
        val halves = ShapeOps.split(square, Pt(200.0, -50.0), Pt(200.0, 350.0))
        assertEquals("a cut makes two pieces", 2, halves.size)
        val total = halves.sumOf { ShapeOps.area(it) }
        assertEquals("nothing lost in the cut", whole, total, 1e-6)
        halves.forEach { h ->
            assertEquals("each piece is half the room", 200.0, ShapeOps.box(h).wCm, 1e-6)
        }
    }

    @Test
    fun aCutThroughTheMiddleOfASlantedShapeStillAddsUp() {
        val slanted = listOf(Pt(0.0, 0.0), Pt(500.0, 100.0), Pt(400.0, 400.0), Pt(50.0, 300.0))
        val whole = ShapeOps.area(slanted)
        val pieces = ShapeOps.split(slanted, Pt(0.0, 200.0), Pt(500.0, 200.0))
        assertTrue(pieces.size >= 2)
        assertEquals(whole, pieces.sumOf { ShapeOps.area(it) }, 1e-6)
    }

    @Test
    fun joiningTwoShapesBillsTheUnionAndNotTheSum() {
        val left = listOf(Pt(0.0, 0.0), Pt(300.0, 0.0), Pt(300.0, 300.0), Pt(0.0, 300.0))
        val right = listOf(Pt(150.0, 0.0), Pt(450.0, 0.0), Pt(450.0, 300.0), Pt(150.0, 300.0))
        val joined = ShapeOps.combine(left, right, subtract = false)
        assertTrue("the boundary must close", !joined.refused)
        // 300 + 300 with 150 of overlap: 450 x 300 = 135,000 cm², not 180,000.
        // The boolean snaps vertices to its own tolerance, so the area can sit a
        // fraction of a square millimetre away. Nothing he can type is that small.
        assertEquals(
            "area=" + joined.areaCm2 + " rings=" + joined.rings.size + " refused=" + joined.refused,
            135000.0, joined.areaCm2, 0.01
        )
        assertEquals(1, joined.rings.size)
        assertEquals(450.0, ShapeOps.box(joined.rings[0]).wCm, 1e-6)
    }

    @Test
    fun takingOneShapeOutOfAnotherLeavesTheHoleOutOfTheBill() {
        val right = listOf(Pt(200.0, 100.0), Pt(600.0, 100.0), Pt(600.0, 200.0), Pt(200.0, 200.0))
        val cut = ShapeOps.combine(square, right, subtract = true)
        assertTrue(!cut.refused)
        // The room is 400 x 300 = 120,000; the piece taken out is 200 x 100 = 20,000.
        assertEquals(
            "area=" + cut.areaCm2 + " rings=" + cut.rings.size + " refused=" + cut.refused,
            100000.0, cut.areaCm2, 0.01
        )
    }

    @Test
    fun aRefusedOverlayGivesHimNoShapeRatherThanAWrongArea() {
        // A sliver that misses by less than the tolerance is the case the module
        // refuses; whatever it decides, it must never hand back a shape whose area is
        // bigger than the two inputs together.
        val sliver = listOf(
            Pt(0.0, 0.0), Pt(400.0, 1e-7), Pt(400.0, 300.0), Pt(0.0, 300.0)
        )
        val out = ShapeOps.combine(square, sliver, subtract = false)
        if (!out.refused) {
            assertTrue("a union cannot be larger than both shapes", out.areaCm2 <= 120000.0 + 1.0)
        }
    }
}
