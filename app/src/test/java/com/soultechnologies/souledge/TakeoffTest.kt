package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.BoardSize
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Opening
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.Suspension
import com.soultechnologies.souledge.core.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Two worked examples, by hand, from the researched coefficients.
 * If these move, the app is telling a contractor the wrong quantity.
 */
class TakeoffTest {

    private fun close(expected: Double, actual: Double, eps: Double = 0.001, msg: String = "") {
        assertEquals(msg, expected, actual, eps)
    }

    /** Example 1: 4 x 5 m flat ceiling, omega every 50 cm, CD every 100 cm. */
    @Test
    fun flatCeiling_4x5_omega50_cd100() {
        val room = Room(
            type = WorkType.FLAT_CEILING,
            lengthCm = 400,
            widthCm = 500,
            omegaSpacingCm = 50,
            cdSpacingCm = 100,
            hangerSpacingCm = 80,
            boardSize = BoardSize.B120x300,
            layers = 1,
            wastePercent = 10
        )
        val t = Calc.takeoff(room)

        close(20.0, t.areaM2, 0.001, "area")
        close(18.0, t.perimeterM, 0.001, "perimeter")

        val boards = t.line("boards")!!
        close(5.5556, boards.rawExact, 0.001, "boards before waste")
        close(6.1111, boards.exact, 0.001, "boards after waste")
        assertEquals(7, boards.salePieces)

        val omega = t.line("omega")!!
        close(40.0, omega.rawExact, 0.001, "omega metres")
        close(44.0, omega.exact, 0.001, "omega with waste")
        assertEquals(15, omega.salePieces)

        val cd = t.line("cd")!!
        close(20.0, cd.rawExact, 0.001, "cd metres")
        assertEquals(8, cd.salePieces)

        val angle = t.line("angle")!!
        close(18.0, angle.rawExact, 0.001, "angle metres")
        assertEquals(7, angle.salePieces)

        close(25.0, t.hangerPoints, 0.001, "hanger points")
        val jansh = t.line("jansh")!!
        close(27.5, jansh.exact, 0.001, "jansh with waste")
        assertEquals(28, jansh.salePieces)

        val screws = t.line("gypsum_screw")!!
        close(400.0, screws.rawExact, 0.001, "screws")
        assertEquals(1, screws.salePieces)

        val tek = t.line("tek_screw")!!
        close(140.0, tek.rawExact, 0.001, "tek screws")

        close(28.0, t.line("tape")!!.rawExact, 0.001, "tape")
        close(10.0, t.line("compound")!!.rawExact, 0.001, "compound")

        assertEquals(null, t.line("stud"))
        assertEquals(null, t.line("insulation"))
    }

    /** Example 2: 4 m x 3 m partition, single layer, studs every 60 cm. */
    @Test
    fun partition_4x3_singleLayer_studs60() {
        val room = Room(
            type = WorkType.PARTITION,
            lengthCm = 400,
            heightCm = 300,
            studSpacingCm = 60,
            boardSize = BoardSize.B120x300,
            layers = 1,
            wastePercent = 10
        )
        val t = Calc.takeoff(room)

        close(12.0, t.areaM2, 0.001, "area")
        close(14.0, t.perimeterM, 0.001, "perimeter")
        assertEquals(2, t.faces)

        val boards = t.line("boards")!!
        close(6.6667, boards.rawExact, 0.001, "boards before waste")
        close(7.3333, boards.exact, 0.001, "boards after waste")
        assertEquals(8, boards.salePieces)

        val track = t.line("track")!!
        close(14.0, track.rawExact, 0.001, "track metres")
        assertEquals(6, track.salePieces)

        val stud = t.line("stud")!!
        close(20.0, stud.rawExact, 0.001, "stud metres")
        assertEquals(8, stud.salePieces)

        val screws = t.line("gypsum_screw")!!
        close(480.0, screws.rawExact, 0.001, "screws")
        assertEquals(1, screws.salePieces)

        val tek = t.line("tek_screw")!!
        close(28.0, tek.rawExact, 0.001, "tek screws")

        close(33.6, t.line("tape")!!.rawExact, 0.001, "tape")
        close(12.0, t.line("compound")!!.rawExact, 0.001, "compound")

        val ins = t.line("insulation")!!
        close(12.0, ins.rawExact, 0.001, "insulation")
        assertEquals(2, ins.salePieces)

        assertEquals(null, t.line("jansh"))
    }

    /** Two identical ceilings must round once for the job, not once per room. */
    @Test
    fun aggregation_sumsBeforeRounding() {
        val room = Room(
            type = WorkType.FLAT_CEILING,
            lengthCm = 400,
            widthCm = 500,
            omegaSpacingCm = 50,
            cdSpacingCm = 100,
            wastePercent = 10
        )
        val one = Calc.takeoff(room)
        assertEquals(7, one.line("boards")!!.salePieces)

        val both = Calc.aggregate(listOf(one, one))
        val boards = both.first { it.key == "boards" }
        close(12.2222, boards.exact, 0.001, "summed boards")
        assertEquals(13, boards.salePieces)
        assertTrue("rounding once beats rounding twice", boards.salePieces < 14)
    }

    /** A drawn L-shaped room: 4 x 5 m with a 1 x 2 m bite out of one corner. */
    @Test
    fun drawnOutline_areaAndPerimeter() {
        val outline = listOf(
            Pt(0.0, 0.0),
            Pt(400.0, 0.0),
            Pt(400.0, 300.0),
            Pt(300.0, 300.0),
            Pt(300.0, 500.0),
            Pt(0.0, 500.0)
        )
        val room = Room(
            type = WorkType.FLAT_CEILING,
            outline = outline,
            omegaSpacingCm = 50,
            cdSpacingCm = 100,
            wastePercent = 10
        )
        val t = Calc.takeoff(room)
        close(18.0, t.areaM2, 0.001, "L area")
        close(18.0, t.perimeterM, 0.001, "L perimeter")
    }

    /** Openings come out of the area before anything is bought. */
    @Test
    fun openings_areSubtracted() {
        val room = Room(
            type = WorkType.LINING_WALL,
            lengthCm = 400,
            heightCm = 300,
            openings = listOf(Opening("d1", 90, 210, 1, true))
        )
        val t = Calc.takeoff(room)
        close(12.0 - 1.89, t.areaM2, 0.001, "area with a door")
    }

    /** The two suspension systems are different parts, never mixed. */
    @Test
    fun suspensionSystemsAreDifferentParts() {
        val base = Room(type = WorkType.FLAT_CEILING, lengthCm = 400, widthCm = 500)
        val jansh = Calc.takeoff(base)
        assertTrue(jansh.line("jansh") != null)
        assertEquals(null, jansh.line("tish"))

        val tish = Calc.takeoff(base.copy(suspension = Suspension.TISH_SET))
        assertEquals(null, tish.line("jansh"))
        assertTrue(tish.line("akmon") != null)
        assertTrue(tish.line("tish") != null)
        assertTrue(tish.line("asfour") != null)
        assertTrue(tish.line("samoula") != null)
        close(tish.line("samoula")!!.rawExact, tish.line("akmon")!!.rawExact * 2, 0.001)
    }

    /**
     * A curved run is measured along the arc. 5.6 m of arc, 1.2 m deep:
     * 5.6 x 1.2 = 6.72 m2, not the 6.0 m2 the 5 m chord would give.
     */
    @Test
    fun aCurveIsMeasuredAlongTheArcNotTheChord() {
        val curve = Room(
            type = WorkType.CURVE,
            lengthCm = 500,
            widthCm = 120,
            arcLengthCm = 560,
            omegaSpacingCm = 40,
            cdSpacingCm = 100,
            wastePercent = 20
        )
        close(6.72, Calc.area(curve), 0.001)
        close(5.6, Calc.perimeter(curve), 0.001)
        // boards 120x300: 6.72 x 0.2778 x 1.2 waste = 2.24 boards, so 3 to buy
        close(6.72 * (1.0 / 3.6), Calc.takeoff(curve).line("boards")!!.rawExact, 0.001)
        assertEquals(3, Calc.takeoff(curve).line("boards")!!.salePieces)
    }

    /** Board coefficient follows the board size. */
    @Test
    fun boardSizeChangesTheCoefficient() {
        val small = Room(type = WorkType.FLAT_CEILING, boardSize = BoardSize.B120x240)
        val big = Room(type = WorkType.FLAT_CEILING, boardSize = BoardSize.B120x300)
        close(0.3472, Calc.takeoff(small).line("boards")!!.rawExact / Calc.area(small), 0.001)
        close(0.2778, Calc.takeoff(big).line("boards")!!.rawExact / Calc.area(big), 0.001)
    }
}
