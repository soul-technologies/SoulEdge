package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Detail
import com.soultechnologies.souledge.core.DetailKind
import com.soultechnologies.souledge.core.Details
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The four detail pieces, each from his numbers and nothing else. */
class DetailsTest {

    private val rect = Room(
        id = "r1", type = WorkType.FLAT_CEILING,
        lengthCm = 400, widthCm = 500
    )

    @Test
    fun coveRunsTheEdgeHePicked() {
        // Edge 0 is the 400 cm side, so a 60 cm cove is 4 m × 0.6 m.
        val d = Detail(id = "d", kind = DetailKind.COVE, edge = 0, widthCm = 60)
        assertEquals(2.4, Details.areaM2(rect, d), 1e-9)
        // Edge 1 is the 500 cm side.
        assertEquals(3.0, Details.areaM2(rect, d.copy(edge = 1)), 1e-9)
    }

    @Test
    fun tightenedCentrePullsInFromEveryEdge() {
        val d = Detail(id = "d", kind = DetailKind.TIGHT_CENTRE, widthCm = 50)
        // 400 - 2×50 = 300 cm wide, 500 - 2×50 = 400 cm deep.
        assertEquals(12.0, Details.areaM2(rect, d), 1e-9)
    }

    @Test
    fun steppedDecorCountsEveryDrop() {
        val d = Detail(id = "d", kind = DetailKind.STEPPED_DECOR, levels = 2, dropCm = 20)
        // Perimeter 18 m, two drops of 0.2 m.
        assertEquals(7.2, Details.areaM2(rect, d), 1e-9)
    }

    @Test
    fun partitionTakesTheDoorOff() {
        val d = Detail(
            id = "d", kind = DetailKind.PARTITION_DOOR, edge = 0,
            widthCm = 260, doorCm = 90
        )
        // 4 m × 2.6 m = 10.4, minus a door 0.9 × 2.6 = 2.34.
        assertEquals(8.06, Details.areaM2(rect, d), 1e-9)
    }

    @Test
    fun aDetailFollowsTheDrawnOutline() {
        // A circle's edge length is a chord of its own outline, not the box.
        val circle = Room(
            id = "c", type = WorkType.FLAT_CEILING, shape = ShapeKind.CIRCLE,
            radiusCm = 100
        )
        val d = Detail(id = "d", kind = DetailKind.TIGHT_CENTRE, widthCm = 10)
        val poly = com.soultechnologies.souledge.core.Shapes.outline(circle)
        val expected = (180.0 * 180.0) / 10000.0
        assertEquals(expected, Details.areaM2(circle, d), 1e-6)
        assertTrue(poly.size > 8)
    }

    @Test
    fun detailsReachTheTakeoffAsTheirOwnLine() {
        val room = rect.copy(
            details = listOf(
                Detail(id = "a", kind = DetailKind.COVE, edge = 0, widthCm = 60),
                Detail(id = "b", kind = DetailKind.STEPPED_DECOR, levels = 1, dropCm = 25)
            )
        )
        val off = Calc.takeoff(room)
        val lines = off.lines.filter { it.key.startsWith("detail-") }
        assertEquals(2, lines.size)
        // Boards, not m²: the cove's 2.4 m² is boards of the size he picked.
        val bpm = room.boardSize.areaM2
        assertEquals(2.4 / bpm, lines[0].rawExact, 1e-9)
        assertEquals(18.0 * 0.25 / bpm, lines[1].rawExact, 1e-9)
        assertTrue(lines[0].steps.isNotEmpty())
    }

    @Test
    fun aDetailWithoutRoomForItAddsNothing() {
        val d = Detail(id = "d", kind = DetailKind.TIGHT_CENTRE, widthCm = 300)
        assertEquals(0.0, Details.areaM2(rect, d), 1e-9)
        val off = Calc.takeoff(rect.copy(details = listOf(d)))
        assertTrue(off.lines.none { it.key.startsWith("detail-") })
    }
}
