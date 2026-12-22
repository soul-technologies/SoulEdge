package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Homography
import com.soultechnologies.souledge.core.Pt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The photo plane: four corners he taps are enough to put his drawing on the ceiling
 * in the picture, and to know what a finger on the picture means in centimetres.
 */
class HomographyTest {

    /** A 4 m x 3 m ceiling seen from below, slightly turned, as a camera would see it. */
    private val plane = listOf(Pt(0.0, 0.0), Pt(400.0, 0.0), Pt(400.0, 300.0), Pt(0.0, 300.0))
    private val photo = listOf(Pt(120.0, 90.0), Pt(980.0, 140.0), Pt(900.0, 720.0), Pt(160.0, 660.0))

    @Test
    fun theFourCornersLandOnTheFourTaps() {
        val h = Homography.fromFourPoints(plane, photo)!!
        plane.forEachIndexed { i, p ->
            val q = h.toPhoto(p)
            assertEquals(photo[i].xCm, q.xCm, 1e-6)
            assertEquals(photo[i].yCm, q.yCm, 1e-6)
        }
    }

    @Test
    fun aPointInsideTheCeilingLandsInsideThePicture() {
        val h = Homography.fromFourPoints(plane, photo)!!
        val centre = h.toPhoto(Pt(200.0, 150.0))
        // The middle of the ceiling is inside the four tapped corners.
        assertEquals(true, centre.xCm > 120.0 && centre.xCm < 980.0)
        assertEquals(true, centre.yCm > 90.0 && centre.yCm < 720.0)
    }

    @Test
    fun aFingerOnThePictureComesBackAsCentimetres() {
        val h = Homography.fromFourPoints(plane, photo)!!
        val p = Pt(250.0, 220.0)
        val back = h.toPlane(h.toPhoto(p).xCm, h.toPhoto(p).yCm)
        assertEquals(p.xCm, back.xCm, 1e-6)
        assertEquals(p.yCm, back.yCm, 1e-6)
    }

    @Test
    fun theSameRectangleTappedInAnyOrderStillWorks() {
        val rotated = listOf(plane[1], plane[2], plane[3], plane[0])
        val rotatedPhoto = listOf(photo[1], photo[2], photo[3], photo[0])
        val h = Homography.fromFourPoints(rotated, rotatedPhoto)!!
        val q = h.toPhoto(plane[0])
        assertEquals(photo[0].xCm, q.xCm, 1e-6)
    }

    @Test
    fun threePointsInALineHaveNoPerspective() {
        val bad = listOf(Pt(0.0, 0.0), Pt(100.0, 100.0), Pt(200.0, 200.0), Pt(0.0, 200.0))
        assertNull(Homography.fromFourPoints(bad, photo))
    }

    @Test
    fun aPlaneHePlacesByHandMapsItsMiddleWhereHePutIt() {
        val h = Homography.byHand(Pt(500.0, 400.0), pxPerCm = 2.0, turnDeg = 30.0)
        val q = h.toPhoto(Pt(0.0, 0.0))
        assertEquals(500.0, q.xCm, 1e-6)
        assertEquals(400.0, q.yCm, 1e-6)
        // One centimetre on the plane is two pixels on the picture.
        val one = h.toPhoto(Pt(1.0, 0.0))
        assertEquals(2.0, Math.hypot(one.xCm - 500.0, one.yCm - 400.0), 1e-6)
    }

    @Test
    fun theIdentityLeavesEverythingWhereItIs() {
        val h = Homography.identity()
        val q = h.toPhoto(Pt(42.0, 17.0))
        assertEquals(42.0, q.xCm, 1e-9)
        assertEquals(17.0, q.yCm, 1e-9)
    }

    @Test
    fun aRealPhotoCornerSolvesInMilliseconds() {
        // The solve runs when he lifts the fourth finger; it must not stall the screen.
        val start = System.nanoTime()
        repeat(200) { Homography.fromFourPoints(plane, photo) }
        val per = (System.nanoTime() - start) / 200.0 / 1_000_000.0
        assertNotNull(Homography.fromFourPoints(plane, photo))
        println("HOMOGRAPHY_SOLVE_MS=$per")
        assertEquals(true, per < 5.0)
    }
}
