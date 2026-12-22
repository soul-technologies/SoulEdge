package com.soultechnologies.souledge.measure

import com.soultechnologies.souledge.core.measure.ArabicMeasureParser
import com.soultechnologies.souledge.core.measure.ArabicMeasureParser.LengthUnit
import com.soultechnologies.souledge.core.measure.ArabicMeasureParser.ShapeKind
import com.soultechnologies.souledge.core.measure.ArabicMeasureParser.RefusalReason
import com.soultechnologies.souledge.core.measure.ArabicMeasureParser.MeasureRole
import com.soultechnologies.souledge.core.measure.ArabicMeasureParser.Anchor
import com.soultechnologies.souledge.core.measure.Measurement
import com.soultechnologies.souledge.core.measure.Position
import com.soultechnologies.souledge.core.measure.Spacing
import com.soultechnologies.souledge.core.measure.ItemCount
import com.soultechnologies.souledge.core.measure.Refusal
import com.soultechnologies.souledge.core.measure.MeasureParse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ArabicMeasureParserTest
 *
 * Every case below is a sentence a ceiling and gypsum contractor in Egypt would actually
 * say or dictate, not a sentence written to fit the parser. Run with the repo's normal
 * unit tests: `./gradlew :app:testDebugUnitTest --tests '*ArabicMeasureParserTest*'`.
 *
 * The refusal cases matter as much as the accepted ones: a parser that draws a wrong wall
 * is worse than one that says it did not understand.
 */
class ArabicMeasureParserTest {

    private val cm = LengthUnit.CENTIMETRE
    private val m = LengthUnit.METRE

    private fun parse(text: String, defaultUnit: LengthUnit? = null, defaultKind: ShapeKind? = null) =
        ArabicMeasureParser.parse(text, defaultUnit, defaultKind)

    private fun assertCm(expected: Double, actual: Double?, what: String) {
        assertNotNull("$what: expected $expected cm but was null", actual)
        assertEquals("$what", expected, actual!!, 0.001)
    }

    private fun assertRefused(expected: RefusalReason, p: MeasureParse) {
        val refusal = p.refusal
        assertNotNull("expected a refusal ($expected) but the sentence was accepted", refusal)
        assertEquals("refusal reason", expected, refusal!!.reason)
    }

    // ------------------------------------------------------------------------------------
    // The sentences from the brief
    // ------------------------------------------------------------------------------------

    @Test
    fun aWallThreeMetres() {
        val p = parse("حيطة تلات متر")
        assertTrue(p.accepted)
        assertEquals(ShapeKind.WALL, p.kind)
        assertCm(300.0, p.lengthCm, "wall length")
    }

    @Test
    fun aCeilingFourByThreeWithMetresAssumed() {
        val p = parse("سقف ٤ في ٣", m)
        assertTrue(p.accepted)
        assertEquals(ShapeKind.CEILING, p.kind)
        assertCm(400.0, p.lengthCm, "ceiling length")
        assertCm(300.0, p.widthCm, "ceiling width")
        assertCm(120000.0, p.areaCm2, "ceiling area")
    }

    @Test
    fun aCeilingFourByThreeWithNoUnitIsRefusedRatherThanGuessed() {
        val p = parse("سقف ٤ في ٣")
        assertRefused(RefusalReason.MISSING_UNIT, p)
        // What it did understand is still there, so the screen can ask "metres or cm?".
        assertEquals(2, p.measurements.size)
        assertEquals(4.0, p.measurements[0].rawValue, 0.001)
        assertNull(p.measurements[0].valueCm)
    }

    @Test
    fun metreAndAHalf() {
        val p = parse("حيطة متر ونص")
        assertTrue(p.accepted)
        assertCm(150.0, p.lengthCm, "wall length")
    }

    @Test
    fun halfAMetre() {
        val p = parse("حيطة نص متر")
        assertTrue(p.accepted)
        assertCm(50.0, p.lengthCm, "wall length")
    }

    @Test
    fun quarterOfAMetre() {
        val p = parse("فتحة ربع متر")
        assertTrue(p.accepted)
        assertEquals(ShapeKind.OPENING, p.kind)
        assertCm(25.0, p.lengthCm, "opening width")
    }

    @Test
    fun twentyFiveCentimetres() {
        val p = parse("فتحة ٢٥ سم")
        assertTrue(p.accepted)
        assertCm(25.0, p.lengthCm, "opening width")
    }

    @Test
    fun aHundredAndTwenty() {
        val p = parse("حيطة مية وعشرين", cm)
        assertTrue(p.accepted)
        assertCm(120.0, p.lengthCm, "wall length")
        // He said no unit; the caller's default supplied it, and says so.
        assertTrue(!p.measurements[0].unitStated)
    }

    @Test
    fun twoMetresAsTheDual() {
        val p = parse("حيطة اتنين متر")
        assertTrue(p.accepted)
        assertCm(200.0, p.lengthCm, "wall length")
    }

    @Test
    fun ninetyFive() {
        val p = parse("فتحة خمسة وتسعين", cm)
        assertTrue(p.accepted)
        assertCm(95.0, p.lengthCm, "opening width")
    }

    @Test
    fun anOpeningTwentyAcrossAtFiftyFromTheWall() {
        val p = parse("فتحة نور عشرين سنتي على خمسين من الحيطة", cm)
        assertTrue(p.accepted)
        assertEquals(ShapeKind.OPENING, p.kind)
        assertCm(20.0, p.lengthCm, "opening width")
        val position = p.position
        assertNotNull("position", position)
        assertCm(50.0, position!!.valueCm, "position")
        assertEquals(Anchor.WALL, position.anchor)
    }

    @Test
    fun theSameOpeningRefusedWhenTheDistanceHasNoUnit() {
        val p = parse("فتحة نور عشرين سنتي على خمسين من الحيطة")
        assertRefused(RefusalReason.MISSING_UNIT, p)
        // The 20 cm and the anchor were still understood; only the 50 is in doubt.
        assertCm(20.0, p.lengthCm, "opening width")
        assertEquals(Anchor.WALL, p.position?.anchor)
        assertEquals(50.0, p.position?.rawValue ?: 0.0, 0.001)
    }

    // ------------------------------------------------------------------------------------
    // How the numbers arrive: digits, words, spellings
    // ------------------------------------------------------------------------------------

    @Test
    fun westernDigits() {
        val p = parse("حيطة 25 سم")
        assertTrue(p.accepted)
        assertCm(25.0, p.lengthCm, "wall length")
    }

    @Test
    fun arabicIndicDigits() {
        val p = parse("حيطة ٢٥ سم")
        assertTrue(p.accepted)
        assertCm(25.0, p.lengthCm, "wall length")
    }

    @Test
    fun aSingleLetterMeansMetre() {
        val p = parse("حيطة ٣ م")
        assertTrue(p.accepted)
        assertCm(300.0, p.lengthCm, "wall length")
    }

    @Test
    fun theWordSantimeter() {
        val p = parse("حيطة ٣ سنتيمتر")
        assertTrue(p.accepted)
        assertCm(3.0, p.lengthCm, "wall length")
    }

    @Test
    fun theWordSantimeterShortened() {
        val p = parse("حيطة ٣ سنتي")
        assertTrue(p.accepted)
        assertCm(3.0, p.lengthCm, "wall length")
    }

    @Test
    fun pluralMetres() {
        val p = parse("حيطة ٣ امتار")
        assertTrue(p.accepted)
        assertCm(300.0, p.lengthCm, "wall length")
    }

    @Test
    fun theUnitGluedToTheNumber() {
        val p = parse("حيطة ٣متر")
        assertTrue(p.accepted)
        assertCm(300.0, p.lengthCm, "wall length")
    }

    @Test
    fun theUnitGluedToTheDigit() {
        val p = parse("حيطة ٤م وعرضها ٣م")
        assertTrue(p.accepted)
        assertCm(400.0, p.lengthCm, "wall length")
        assertCm(300.0, p.widthCm, "wall width")
    }

    @Test
    fun arabicDecimalSeparator() {
        val p = parse("حيطة ٤٫٥ متر")
        assertTrue(p.accepted)
        assertCm(450.0, p.lengthCm, "wall length")
    }

    @Test
    fun decimalPoint() {
        val p = parse("حيطة ٤.٢٥ متر")
        assertTrue(p.accepted)
        assertCm(425.0, p.lengthCm, "wall length")
    }

    @Test
    fun halfAMetreWrittenAsADecimal() {
        val p = parse("حيطة ٠.٥ متر")
        assertTrue(p.accepted)
        assertCm(50.0, p.lengthCm, "wall length")
    }

    @Test
    fun compoundHundredsAndUnits() {
        val p = parse("حيطة مية وخمسة وعشرين", cm)
        assertTrue(p.accepted)
        assertCm(125.0, p.lengthCm, "wall length")
    }

    @Test
    fun aThousandTimesASpokenMultiplier() {
        val p = parse("حيطة تلات تلاف سم")
        assertTrue(p.accepted)
        assertCm(3000.0, p.lengthCm, "wall length")
    }

    @Test
    fun egyptianEleven() {
        val p = parse("حيطة حداشر متر")
        assertTrue(p.accepted)
        assertCm(1100.0, p.lengthCm, "wall length")
    }

    // ------------------------------------------------------------------------------------
    // More than one measurement, kept apart
    // ------------------------------------------------------------------------------------

    @Test
    fun lengthAndHeightInDifferentUnitsAreNotConfused() {
        val p = parse("حيطة ٣ متر وارتفاعها ٢٥٠ سم")
        assertTrue(p.accepted)
        assertCm(300.0, p.lengthCm, "wall length")
        assertCm(250.0, p.heightCm, "wall height")
    }

    @Test
    fun ceilingAndItsHeight() {
        val p = parse("سقف ٤ في ٣ متر وارتفاعه ٢٨٠ سم")
        assertTrue(p.accepted)
        assertCm(400.0, p.lengthCm, "ceiling length")
        assertCm(300.0, p.widthCm, "ceiling width")
        assertCm(280.0, p.heightCm, "ceiling height")
    }

    @Test
    fun aUnitStatedOnceForThePairOnTheSecondNumber() {
        val p = parse("سقف ٤ في ٣ متر")
        assertTrue(p.accepted)
        assertCm(400.0, p.lengthCm, "ceiling length")
        assertCm(300.0, p.widthCm, "ceiling width")
        assertEquals(MeasureRole.LENGTH, p.measurements[0].role)
        assertTrue("the first number's unit was carried over", !p.measurements[0].unitStated)
        assertTrue("the second number's unit was said", p.measurements[1].unitStated)
    }

    @Test
    fun aUnitStatedOnceForThePairOnTheFirstNumber() {
        val p = parse("سقف ٤ متر في ٣")
        assertTrue(p.accepted)
        assertCm(400.0, p.lengthCm, "ceiling length")
        assertCm(300.0, p.widthCm, "ceiling width")
    }

    @Test
    fun twoSidesInDifferentUnitsStayDifferent() {
        val p = parse("حيطة ٣ متر في ٢٥٠ سم")
        assertTrue(p.accepted)
        assertCm(300.0, p.lengthCm, "wall length")
        assertCm(250.0, p.widthCm, "wall width")
    }

    @Test
    fun wallWidthAfterTheLength() {
        val p = parse("حيطة ٥ متر وعرضها ٢.٥ متر")
        assertTrue(p.accepted)
        assertCm(500.0, p.lengthCm, "wall length")
        assertCm(250.0, p.widthCm, "wall width")
    }

    // ------------------------------------------------------------------------------------
    // Shapes, counts, spacing, positions
    // ------------------------------------------------------------------------------------

    @Test
    fun aCircleByItsDiameter() {
        val p = parse("دايرة قطرها ٦٠ سم")
        assertTrue(p.accepted)
        assertEquals(ShapeKind.CIRCLE, p.kind)
        assertCm(60.0, p.diameterCm, "diameter")
    }

    @Test
    fun aCircleByItsRadiusIsDoubled() {
        val p = parse("دايرة نص قطرها ٣٠ سم")
        assertTrue(p.accepted)
        assertEquals(ShapeKind.CIRCLE, p.kind)
        assertCm(30.0, p.ofRole(MeasureRole.RADIUS)?.valueCm, "radius")
        assertCm(60.0, p.diameterCm, "diameter")
    }

    @Test
    fun aLine() {
        val p = parse("خط ٢ متر")
        assertTrue(p.accepted)
        assertEquals(ShapeKind.LINE, p.kind)
        assertCm(200.0, p.lengthCm, "line length")
    }

    @Test
    fun aFloor() {
        val p = parse("أرضية ٣ في ٤ متر")
        assertTrue(p.accepted)
        assertEquals(ShapeKind.FLOOR, p.kind)
        assertCm(300.0, p.lengthCm, "floor length")
        assertCm(400.0, p.widthCm, "floor width")
    }

    @Test
    fun sixSpotsAndTheirSpacing() {
        val p = parse("٦ سبوتات كل ٨٠ سنتي")
        assertTrue(p.accepted)
        assertEquals(ShapeKind.OPENING, p.kind)
        assertEquals(6, p.count?.count)
        assertCm(80.0, p.spacing?.valueCm, "spacing")
    }

    @Test
    fun spotsOnTheCeilingIsOneShapeNotTwo() {
        val p = parse("٥ سبوتات على السقف")
        assertTrue("'على السقف' is a place, not a second shape", p.accepted)
        assertEquals(ShapeKind.OPENING, p.kind)
        assertEquals(5, p.count?.count)
    }

    @Test
    fun aPositionFromTheCorner() {
        val p = parse("فتحة ٣٠ سم على بعد ٤٠ من الركنة", cm)
        assertTrue(p.accepted)
        assertCm(30.0, p.lengthCm, "opening width")
        assertEquals(Anchor.CORNER, p.position?.anchor)
        assertCm(40.0, p.position?.valueCm, "position")
    }

    @Test
    fun aDirectionWithNoDistanceIsHandedBackNotDropped() {
        val p = parse("خط ٢ متر من الشمال")
        assertTrue(p.accepted)
        assertCm(200.0, p.lengthCm, "line length")
        assertEquals(Anchor.LEFT, p.unplacedAnchor)
        assertNull(p.position)
    }

    @Test
    fun theCallerCanSupplyTheShapeWhenHeIsAlreadyDrawingOne() {
        val p = parse("٣ متر", defaultKind = ShapeKind.WALL)
        assertTrue(p.accepted)
        assertEquals(ShapeKind.WALL, p.kind)
        assertCm(300.0, p.lengthCm, "wall length")
    }

    // ------------------------------------------------------------------------------------
    // Refusals: the path that stops a wrong wall being drawn
    // ------------------------------------------------------------------------------------

    @Test
    fun emptySentence() {
        assertRefused(RefusalReason.EMPTY, parse(""))
    }

    @Test
    fun spacesOnly() {
        assertRefused(RefusalReason.EMPTY, parse("   "))
    }

    @Test
    fun aShapeWithNoNumber() {
        assertRefused(RefusalReason.NO_MEASUREMENT, parse("حيطة"))
    }

    @Test
    fun chatterWithNoMeasurement() {
        assertRefused(RefusalReason.NO_MEASUREMENT, parse("عايز حيطة حلوة"))
    }

    @Test
    fun aNumberWithNoUnitAndNoDefault() {
        val p = parse("حيطة خمسة وتسعين")
        assertRefused(RefusalReason.MISSING_UNIT, p)
        // The number survives for the screen: "95 — metre or centimetre?"
        assertEquals(95.0, p.measurements[0].rawValue, 0.001)
        assertNull(p.measurements[0].valueCm)
    }

    @Test
    fun aThirdOfAMetreIsRefusedNotRounded() {
        assertRefused(RefusalReason.AMBIGUOUS_FRACTION, parse("حيطة تلت متر"))
    }

    @Test
    fun millimetresAreNotThisParsersJob() {
        assertRefused(RefusalReason.UNSUPPORTED_UNIT, parse("حيطة ٣ مم"))
    }

    @Test
    fun squareMetresAreNotALength() {
        assertRefused(RefusalReason.UNSUPPORTED_UNIT, parse("حيطة ٣ متر مربع"))
    }

    @Test
    fun twoShapesInOneSentence() {
        assertRefused(RefusalReason.AMBIGUOUS_KIND, parse("حيطة فيها فتحة ٢٥ سم"))
    }

    @Test
    fun twoValuesForTheSameRole() {
        assertRefused(RefusalReason.CONFLICTING_MEASUREMENTS, parse("حيطة ٣ متر و٢٥٠ سم"))
    }

    @Test
    fun threeDimensions() {
        assertRefused(RefusalReason.TOO_MANY_DIMENSIONS, parse("سقف ٤ في ٣ في ٢", m))
    }

    @Test
    fun twoNumbersWithNothingJoiningThemAreNotAddedTogether() {
        // A naive parser reads "3 5" as 35 or 8. This one refuses.
        assertRefused(RefusalReason.MISSING_UNIT, parse("حيطة 3 5 متر"))
    }

    @Test
    fun measurementsWithNoShapeNamed() {
        val p = parse("٣ متر")
        assertRefused(RefusalReason.MISSING_KIND, p)
        assertCm(300.0, p.lengthCm, "the length is still understood")
    }

    // ------------------------------------------------------------------------------------
    // Evidence for the screen: where each number came from
    // ------------------------------------------------------------------------------------

    @Test
    fun everyValuePointsAtTheTextItCameFrom() {
        val p = parse("فتحة نور عشرين سنتي على خمسين من الحيطة", cm)
        assertTrue(p.accepted)
        for (measurement in p.measurements) {
            assertEquals(
                "measurement span",
                measurement.source,
                p.normalized.substring(measurement.start, measurement.end)
            )
        }
        val position = p.position
        assertNotNull("position", position)
        assertEquals(
            "position span",
            position!!.source,
            p.normalized.substring(position.start, position.end)
        )
    }

    @Test
    fun theNormalisedTextIsWhatTheSpansPointInto() {
        val p = parse("حيطة ٤٫٥ متر")
        assertEquals("حيطه 4.5 متر", p.normalized)
    }

    @Test
    fun parsingIsDeterministic() {
        val a = parse("سقف ٤ في ٣ متر")
        val b = parse("سقف ٤ في ٣ متر")
        assertEquals(a, b)
    }
}
