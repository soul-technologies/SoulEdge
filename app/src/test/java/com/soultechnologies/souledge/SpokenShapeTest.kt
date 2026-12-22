package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.SpokenShape
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.core.measure.ArabicMeasureParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A sentence becomes a shape only when the sentence really says one.
 *
 * The bar is the one he set: a wrong sentence must never draw a wrong wall. So these
 * check the sentences he actually says, and check that the ones that cannot be read
 * safely come back as a refusal he can read, with no shape at all.
 */
class SpokenShapeTest {

    private fun room(text: String): Room? = SpokenShape.read(text).room

    @Test
    fun aWallThreeMetresLongIsThreeMetres() {
        val r = room("حيطة تلات متر")
        assertTrue("a wall three metres must be understood", r != null)
        assertEquals(WorkType.LINING_WALL, r!!.type)
        assertEquals(300, r.lengthCm)
        assertEquals(300, r.heightCm)
    }

    @Test
    fun aCeilingFourByThreeKeepsBothNumbers() {
        // Two bare numbers as a size pair can only be metres, and the line he confirms
        // says so: "فهمت (بالمتر)".
        val out = SpokenShape.read("سقف ٤ في ٣")
        val r = out.room
        assertTrue("a 4 by 3 ceiling must be understood", r != null)
        assertTrue("and must say the unit was read as metres", out.lineAr.contains("بالمتر"))
        assertEquals(WorkType.FLAT_CEILING, r!!.type)
        assertEquals(400, r.lengthCm)
        assertEquals(300, r.widthCm)
    }

    @Test
    fun halvesAndDigitsAreReadTheWayHeSaysThem() {
        // "متر ونص" is 150, and "٢٥ سم" is 25: the parser folds the Arabic digits.
        assertEquals(150, room("حيطة متر ونص")?.lengthCm)
        assertEquals(25, room("حيطة ٢٥ سم")?.lengthCm)
    }

    @Test
    fun aBareNumberIsRefusedRatherThanGivenAUnit() {
        val out = SpokenShape.read("حيطة خمسة وتسعين")
        assertTrue("a number with no unit must be refused", out.refused)
        assertNull("and must draw nothing", out.room)
        assertTrue(out.lineAr.isNotBlank())
    }

    @Test
    fun aSentenceWithNoShapeIsRefused() {
        val out = SpokenShape.read("خمسة متر")
        assertTrue(out.refused)
        assertNull(out.room)
    }

    @Test
    fun millimetresAreNotSilentlyConverted() {
        // 12.5 mm is board thickness, not a wall. Refusing is the safe answer.
        val out = SpokenShape.read("حيطة ١٢ مللي")
        assertTrue(out.refused)
        assertNull(out.room)
    }

    @Test
    fun aCircleKeepsItsDiameter() {
        val out = SpokenShape.read("دايرة قطرها مترين")
        assertTrue(out.room != null)
        assertEquals(ShapeKind.CIRCLE, out.room!!.shape)
        assertEquals(100, out.room!!.radiusCm)
    }

    @Test
    fun everyAcceptedSentenceSaysWhatWasUnderstood() {
        listOf("حيطة تلات متر", "سقف ٤ في ٣", "حيطة متر ونص").forEach { s ->
            val out = SpokenShape.read(s)
            if (!out.refused) {
                assertTrue("the screen must say what it understood: $s", out.lineAr.isNotBlank())
                assertTrue("and the shape must have a real size", (out.room?.lengthCm ?: 0) >= 10)
            }
        }
    }

    @Test
    fun theDefaultUnitIsOnlyUsedWhenHeAsksForIt() {
        // With no default the bare number is refused; with centimetres it is accepted.
        assertTrue(SpokenShape.read("حيطة خمسة وتسعين").refused)
        val withCm = SpokenShape.read("حيطة خمسة وتسعين", ArabicMeasureParser.LengthUnit.CENTIMETRE)
        assertTrue(!withCm.refused)
        assertEquals(95, withCm.room?.lengthCm)
    }
}
