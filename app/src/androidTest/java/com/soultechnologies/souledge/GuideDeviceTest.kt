package com.soultechnologies.souledge

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.soultechnologies.souledge.core.Guide
import com.soultechnologies.souledge.core.GuideMilestone
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.data.Store
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The guide on a real device, moved the way the app moves it: by doing the work
 * through the same AppState calls the buttons call. Nothing here touches the guide
 * directly, so this test proves the wiring, not the list.
 */
@RunWith(AndroidJUnit4::class)
class GuideDeviceTest {

    private fun freshState(): AppState {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = Store(context)
        // A clean sheet, the way a new man meets the app.
        store.saveGuideDone(emptySet())
        store.saveGuideOn(true)
        val state = AppState(store)
        state.guideDone = emptySet()
        state.startGuide()
        return state
    }

    @Test
    fun theGuideOnlyMovesWhenTheWorkIsActuallyDone() {
        val state = freshState()
        assertEquals(GuideMilestone.PROJECT, state.guideStep!!.milestone)

        // Opening things changes nothing.
        state.guideOn = true
        assertEquals(1, state.guideNumber)
        assertEquals(GuideMilestone.PROJECT, state.guideStep!!.milestone)

        // A real new job.
        state.newProject("شغل تجريبي")
        assertEquals(GuideMilestone.ROOM_BY_HAND, state.guideStep!!.milestone)

        // A real hand-drawn room: the shell marks this when the drawing is accepted.
        state.markGuide(GuideMilestone.ROOM_BY_HAND)
        assertEquals(GuideMilestone.ROOM_BY_WORDS, state.guideStep!!.milestone)

        // A shape from words: a ceiling he described, so the words step and the
        // ceiling step are both behind him in one go.
        state.addSpokenRoom(
            com.soultechnologies.souledge.core.Room(
                id = "x",
                name = "سقف",
                type = WorkType.FLAT_CEILING
            )
        )
        assertTrue(state.working!!.rooms.any { it.type == WorkType.FLAT_CEILING })
        assertEquals(GuideMilestone.SPOT_LINE, state.guideStep!!.milestone)

        // A real spot line, added the way the button adds it.
        state.addRoom(WorkType.LIGHT_COVE)
        assertTrue(state.working!!.rooms.any { it.type == WorkType.LIGHT_COVE })
        assertEquals(GuideMilestone.PRICES, state.guideStep!!.milestone)

        // A real price change.
        state.updatePrices(state.prices.with(com.soultechnologies.souledge.core.MaterialKeys.BOARD_125, 999.0))
        assertEquals(GuideMilestone.THREE_D, state.guideStep!!.milestone)

        // The 3D door and the export are marked by the shell and the project screen.
        state.markGuide(GuideMilestone.THREE_D)
        state.markGuide(GuideMilestone.EXPORT)
        assertTrue(Guide.finished(state.guideDone))
        assertEquals(Guide.steps.size, state.guideNumber)
    }

    @Test
    fun stoppingTheGuideIsRememberedAndItDoesNotComeBackOnItsOwn() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = Store(context)
        store.saveGuideDone(emptySet())
        store.markGuideShown()
        store.saveGuideOn(false)

        val first = AppState(store)
        assertFalse("the guide must not open by itself after the first run", first.guideOn)

        first.startGuide()
        assertTrue(first.guideOn)
        first.stopGuide()
        assertFalse(first.guideOn)

        // A fresh state, as if the app were opened again: still off.
        val second = AppState(store)
        assertFalse(second.guideOn)
    }

    @Test
    fun theFirstRunEverIntroducesItselfAndOnlyOnce() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // A phone that has never had the app: no stored anything.
        context.getSharedPreferences("souledge", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()

        val first = AppState(Store(context))
        assertTrue("the very first run shows the guide by itself", first.guideOn)
        first.stopGuide()

        val second = AppState(Store(context))
        assertFalse("and it never opens by itself again", second.guideOn)
    }
}
