package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Guide
import com.soultechnologies.souledge.core.GuideMilestone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The walkthrough, tested without a phone.
 *
 * The property that matters is the one he asked for: a step is behind him only when
 * the thing itself happened. So every test here moves the guide by doing the work,
 * and the one that guards against "it moved on its own" does nothing at all.
 */
class GuideTest {

    @Test
    fun anEmptyAppStandsOnTheFirstStep() {
        val step = Guide.current(emptySet())
        assertNotNull(step)
        assertEquals(GuideMilestone.PROJECT, step!!.milestone)
        assertEquals(1, Guide.number(emptySet()))
        assertFalse(Guide.finished(emptySet()))
    }

    @Test
    fun nothingAdvancesTheGuideByItself() {
        // No milestone, no movement: opening screens, waiting, or re-reading the
        // step changes nothing at all.
        val done = emptySet<String>()
        repeat(50) {
            assertEquals(GuideMilestone.PROJECT, Guide.current(done)!!.milestone)
        }
        assertEquals(1, Guide.number(done))
    }

    @Test
    fun eachStepWaitsForItsOwnWork() {
        var done: Set<String> = emptySet()

        done = Guide.mark(done, GuideMilestone.PROJECT)
        assertEquals(GuideMilestone.ROOM_BY_HAND, Guide.current(done)!!.milestone)

        done = Guide.mark(done, GuideMilestone.ROOM_BY_HAND)
        assertEquals(GuideMilestone.ROOM_BY_WORDS, Guide.current(done)!!.milestone)

        done = Guide.mark(done, GuideMilestone.ROOM_BY_WORDS)
        assertEquals(GuideMilestone.CEILING, Guide.current(done)!!.milestone)

        done = Guide.mark(done, GuideMilestone.CEILING)
        assertEquals(GuideMilestone.SPOT_LINE, Guide.current(done)!!.milestone)

        done = Guide.mark(done, GuideMilestone.SPOT_LINE)
        assertEquals(GuideMilestone.PRICES, Guide.current(done)!!.milestone)

        done = Guide.mark(done, GuideMilestone.PRICES)
        assertEquals(GuideMilestone.THREE_D, Guide.current(done)!!.milestone)

        done = Guide.mark(done, GuideMilestone.THREE_D)
        assertEquals(GuideMilestone.EXPORT, Guide.current(done)!!.milestone)

        done = Guide.mark(done, GuideMilestone.EXPORT)
        assertNull(Guide.current(done))
        assertTrue(Guide.finished(done))
    }

    @Test
    fun skippingAheadInTheMiddleDoesNotFinishTheGuide() {
        // Doing the last step first must not carry him past the steps he skipped.
        val done = Guide.mark(emptySet(), GuideMilestone.EXPORT)
        assertEquals(GuideMilestone.PROJECT, Guide.current(done)!!.milestone)
        assertFalse(Guide.finished(done))
    }

    @Test
    fun doingTheSameThingTwiceChangesNothing() {
        val once = Guide.mark(emptySet(), GuideMilestone.PROJECT)
        val twice = Guide.mark(once, GuideMilestone.PROJECT)
        assertEquals(once, twice)
        assertEquals(1, Guide.done(twice).size)
    }

    @Test
    fun progressIsTheCountOfRealWorkDone() {
        assertEquals(0f, Guide.progress(emptySet()), 0.0001f)
        val half = Guide.steps.take(Guide.steps.size / 2)
            .fold(emptySet<String>()) { acc, s -> Guide.mark(acc, s.milestone) }
        assertEquals(0.5f, Guide.progress(half), 0.0001f)
        val all = Guide.steps.fold(emptySet<String>()) { acc, s -> Guide.mark(acc, s.milestone) }
        assertEquals(1f, Guide.progress(all), 0.0001f)
    }

    @Test
    fun aNameThatIsNotAStepIsIgnored() {
        // A stored set from an older build must not break the guide.
        val done = setOf("PROJECT", "SOMETHING_ELSE")
        assertEquals(1, Guide.done(done).size)
        assertEquals(GuideMilestone.ROOM_BY_HAND, Guide.current(done)!!.milestone)
    }

    @Test
    fun everyStepIsOneShortArabicLineAndOneEnglishLine() {
        for (s in Guide.steps) {
            assertTrue("empty arabic line for ${s.milestone}", s.ar.isNotBlank())
            assertTrue("empty english line for ${s.milestone}", s.en.isNotBlank())
            assertTrue(
                "the arabic order for ${s.milestone} is a label, not an instruction: ${s.ar.length}",
                s.ar.length <= 90
            )
            assertTrue(
                "the arabic line for ${s.milestone} has no arabic in it",
                s.ar.any { it in '\u0600'..'\u06FF' }
            )
            // A step has to teach: why it matters, and what he should see.
            assertTrue("no reason given for ${s.milestone}", s.whyAr.length >= 30)
            assertTrue("no expected result for ${s.milestone}", s.seeAr.length >= 30)
            assertTrue("no english reason for ${s.milestone}", s.whyEn.length >= 30)
            assertTrue("no english result for ${s.milestone}", s.seeEn.length >= 30)
        }
    }

    @Test
    fun everyScreenThatHasALearnButtonHasSomethingToSay() {
        val keys = listOf(
            "home", "room", "editor", "project", "prices", "threed",
            "draw", "quote", "projects", "templates", "about"
        )
        for (k in keys) {
            val beats = Guide.learn(k)
            assertTrue("no beats for $k", beats.size >= 2)
            for (b in beats) {
                assertTrue("beat without arabic on $k", b.ar.any { it in '\u0600'..'\u06FF' })
                assertTrue("beat zone out of range on $k", b.zone in 0..2)
                // Two or three real sentences, not two words.
                assertTrue("beat on $k is too thin: ${b.ar}", b.ar.length >= 60)
                assertTrue("beat on $k is too long: ${b.ar.length}", b.ar.length <= 260)
                assertTrue("beat on $k has no english", b.en.length >= 40)
            }
        }
    }
}
