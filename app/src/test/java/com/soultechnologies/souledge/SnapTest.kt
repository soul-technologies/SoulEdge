package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.Snap
import com.soultechnologies.souledge.core.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A finger is not a ruler. What he touches is pulled to the nearest thing worth
 * attaching to, and the screen is told what it caught.
 */
class SnapTest {

    private val room = Room(
        id = "a", type = WorkType.FLAT_CEILING,
        lengthCm = 400, widthCm = 300, xCm = 1000, yCm = 1000
    )

    @Test
    fun aCornerBeatsEverything() {
        val hit = Snap.nearest(listOf(room), 1403.0, 1002.0, toleranceCm = 10.0)
        assertEquals(Snap.Kind.CORNER, hit.kind)
        assertEquals(1400.0, hit.at.xCm, 1e-9)
        assertEquals(1000.0, hit.at.yCm, 1e-9)
        assertEquals("a", hit.sourceId)
    }

    @Test
    fun theMiddleOfASideIsCaught() {
        // Halfway along the top side of the room.
        val hit = Snap.nearest(listOf(room), 1204.0, 1003.0, toleranceCm = 10.0)
        assertEquals(Snap.Kind.MIDPOINT, hit.kind)
        assertEquals(1200.0, hit.at.xCm, 1e-9)
    }

    @Test
    fun anEdgeCatchesAPointAlongIt() {
        val hit = Snap.nearest(listOf(room), 1300.0, 1004.0, toleranceCm = 10.0)
        assertEquals(Snap.Kind.EDGE, hit.kind)
        assertEquals(1300.0, hit.at.xCm, 1e-6)
        assertEquals(1000.0, hit.at.yCm, 1e-6)
    }

    @Test
    fun farFromEverythingTheGridTakesIt() {
        val hit = Snap.nearest(listOf(room), 2004.0, 2003.0, toleranceCm = 10.0, gridCm = 50.0)
        assertEquals(Snap.Kind.GRID, hit.kind)
        assertEquals(2000.0, hit.at.xCm, 1e-9)
        assertEquals(2000.0, hit.at.yCm, 1e-9)
    }

    @Test
    fun withNothingInReachHisFingerIsBelieved() {
        val hit = Snap.nearest(listOf(room), 2507.0, 2303.0, toleranceCm = 10.0)
        assertEquals(Snap.Kind.FREE, hit.kind)
        assertEquals(2507.0, hit.at.xCm, 1e-9)
    }

    @Test
    fun theToleranceIsInCentimetresSoItShrinksWhenHeZoomsIn() {
        // Half a centimetre from the corner: caught with a loose tolerance, and with
        // a tight one the finger is believed instead.
        assertEquals(Snap.Kind.CORNER, Snap.nearest(listOf(room), 1400.4, 1000.2, 3.0).kind)
        assertEquals(Snap.Kind.FREE, Snap.nearest(listOf(room), 1400.4, 1000.2, 0.1).kind)
    }

    @Test
    fun aNearlySquareSideIsMadeSquare() {
        val from = Pt(0.0, 0.0)
        val nearly = Pt(300.0, 12.0)
        val snapped = Snap.constrain45(from, nearly)
        assertEquals(0.0, snapped.yCm, 1e-9)
        // The length is kept: only the direction is corrected.
        assertEquals(Math.hypot(300.0, 12.0), snapped.xCm, 1e-9)
    }

    @Test
    fun aDeliberateAngleIsLeftAlone() {
        val from = Pt(0.0, 0.0)
        val at30 = Pt(Math.cos(Math.toRadians(30.0)) * 100, Math.sin(Math.toRadians(30.0)) * 100)
        val out = Snap.constrain45(from, at30)
        assertEquals(at30.xCm, out.xCm, 1e-9)
        assertEquals(at30.yCm, out.yCm, 1e-9)
    }

    @Test
    fun theMarkerShowsOnlyWhenTheDiagonalActuallyCaughtThePoint() {
        val from = Pt(0.0, 0.0)
        // Nearly square: the rule pulls it flat, so the marker is on.
        assertTrue(Snap.lockedTo45(from, Pt(300.0, 12.0)))
        // A deliberate 30°: the rule left it alone, so the marker is off.
        val at30 = Pt(Math.cos(Math.toRadians(30.0)) * 100, Math.sin(Math.toRadians(30.0)) * 100)
        assertFalse(Snap.lockedTo45(from, at30))
        // Exactly on the diagonal: nothing was changed, so nothing is claimed.
        assertFalse(Snap.lockedTo45(from, Pt(100.0, 100.0)))
    }
}
