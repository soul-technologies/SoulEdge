package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.MaterialKeys
import com.soultechnologies.souledge.core.Prices
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A drawing inside a drawing: a light cove drawn inside a flat ceiling, and his
 * switch on whether the cove's area comes off the ceiling or is counted on its own.
 *
 * These are the numbers he will quote a customer from, so they are pinned here.
 */
class NestingTest {

    private fun close(expected: Double, actual: Double, eps: Double = 0.001, msg: String = "") {
        assertEquals(msg, expected, actual, eps)
    }

    /** 4 x 5 m flat ceiling = 20 m². */
    private fun ceiling() = Room(
        id = "c",
        name = "سقف الصالة",
        type = WorkType.FLAT_CEILING,
        lengthCm = 400,
        widthCm = 500,
        omegaSpacingCm = 50,
        cdSpacingCm = 100,
        hangerSpacingCm = 80,
        wastePercent = 10
    )

    /** 3 x 2 m light cove = 6 m², sitting inside the ceiling. */
    private fun cove(deduct: Boolean, x: Int = 50, y: Int = 100) = Room(
        id = "v",
        name = "بيت نور",
        type = WorkType.LIGHT_COVE,
        lengthCm = 300,
        widthCm = 200,
        coveBandCm = 30,
        wastePercent = 15,
        xCm = x,
        yCm = y,
        parentId = "c",
        deductFromParent = deduct
    )

    private fun prices() = Prices(
        map = mapOf(
            MaterialKeys.BOARD_125 to 165.0,
            MaterialKeys.OMEGA to 52.0,
            MaterialKeys.CD to 68.0,
            MaterialKeys.ANGLE to 40.0,
            MaterialKeys.JANSH to 4.5,
            MaterialKeys.GYPSUM_SCREW to 145.0,
            MaterialKeys.TEK_SCREW to 110.0,
            MaterialKeys.TAPE to 45.0,
            MaterialKeys.COMPOUND to 210.0,
            MaterialKeys.BATANIA to 22.0
        ),
        marginPercent = 25
    )

    @Test
    fun areasAreGrossBeforeNesting() {
        close(20.0, Calc.grossArea(ceiling()), 0.001, "ceiling gross")
        close(6.0, Calc.grossArea(cove(true)), 0.001, "cove gross")
    }

    @Test
    fun deductedCoveComesOffTheCeiling() {
        val rooms = listOf(ceiling(), cove(true))
        close(6.0, Calc.deduction(rooms[0], rooms), 0.001, "deduction")
        close(14.0, Calc.netArea(rooms[0], rooms), 0.001, "ceiling net")
        close(6.0, Calc.netArea(rooms[1], rooms), 0.001, "cove net")

        val project = Project(id = "p", name = "job", rooms = rooms)
        close(20.0, project.areaM2, 0.001, "job area: 14 + 6")
        close(14.0, project.takeoffs[0].areaM2, 0.001, "the ceiling bills 14 m²")
        close(6.0, project.takeoffs[1].areaM2, 0.001, "the cove bills its own 6 m²")
    }

    @Test
    fun standaloneCoveIsCountedOnItsOwn() {
        val rooms = listOf(ceiling(), cove(false))
        close(0.0, Calc.deduction(rooms[0], rooms), 0.001, "no deduction")
        close(20.0, Calc.netArea(rooms[0], rooms), 0.001, "ceiling keeps 20")
        val project = Project(id = "p", name = "job", rooms = rooms)
        close(26.0, project.areaM2, 0.001, "job area: 20 + 6")
    }

    @Test
    fun theSwitchChangesTheQuote() {
        val on = Project(id = "a", name = "deducted", rooms = listOf(ceiling(), cove(true)))
        val off = Project(id = "b", name = "on its own", rooms = listOf(ceiling(), cove(false)))
        val quoteOn = on.quote(prices())
        val quoteOff = off.quote(prices())
        assertTrue("the standalone reading must cost more", quoteOff > quoteOn)
        assertNotEquals(quoteOn, quoteOff, 1.0)
    }

    @Test
    fun movingTheNestedShapeChangesNoQuantity() {
        val a = Project(id = "a", name = "here", rooms = listOf(ceiling(), cove(true, 0, 0)))
        val b = Project(id = "b", name = "there", rooms = listOf(ceiling(), cove(true, 120, 60)))
        val la = a.lines().map { it.key to it.salePieces }
        val lb = b.lines().map { it.key to it.salePieces }
        assertEquals("position is not a quantity", la, lb)
        close(a.areaM2, b.areaM2, 0.0001, "area follows the switch, not the position")
    }

    @Test
    fun theStepsShowTheSubtraction() {
        val t = Calc.projectTakeoffs(listOf(ceiling(), cove(true)))[0]
        val boards = t.line("boards") ?: error("no boards line")
        assertTrue(
            "the board steps must show 20 - 6 = 14",
            boards.steps.any { it.expr.contains("20 - 6") && it.expr.contains("14") }
        )
    }

    @Test
    fun aShapeCannotSitInsideItselfOrItsOwnChild() {
        val rooms = listOf(ceiling(), cove(true))
        assertFalse(Calc.canBeParent(rooms, "c", "c"))
        assertFalse(Calc.canBeParent(rooms, "c", "v"))
        assertTrue(Calc.canBeParent(rooms, "v", "c"))
        assertTrue(Calc.canBeParent(rooms, "c", null))
    }

    @Test
    fun aGrandchildNestsThroughTheMiddleShape() {
        val rooms = listOf(
            ceiling(),
            cove(true),
            Room(
                id = "g",
                name = "بيت نور صغير",
                type = WorkType.LIGHT_COVE,
                lengthCm = 100,
                widthCm = 80,
                parentId = "v",
                deductFromParent = true
            )
        )
        close(6.0, Calc.netArea(rooms[1], rooms), 0.001, "the cove keeps its own area")
        close(0.8, Calc.deduction(rooms[1], rooms), 0.001, "the small cove comes off the cove")
        close(5.2, Calc.netArea(rooms[1], rooms), 0.001, "cove net after its own child")
        close(0.8, Calc.netArea(rooms[2], rooms), 0.001, "the grandchild bills itself")
        val project = Project(id = "p", name = "job", rooms = rooms)
        close(20.0, project.areaM2, 0.001, "20 = 14 + 5.2 + 0.8")
    }
}
