package com.soultechnologies.souledge

import com.soultechnologies.souledge.ui.SceneDelivery
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The black 3D editor on his phone was a scene that arrived after the surface had
 * already drawn its one frame, with nobody left to ask for another. These tests hold
 * the order that caused it and the order that fixes it.
 */
class SceneDeliveryTest {

    @Test
    fun aSceneThatArrivesAfterTheSurfaceAsksForADrawAtOnce() {
        val d = SceneDelivery()
        assertFalse("nothing owed before a scene exists", d.owed)
        assertFalse(d.surfaceBecameReady())
        assertTrue("the surface is up, so the scene must be drawn now", d.sceneArrived())
        assertFalse(d.owed)
    }

    @Test
    fun aSceneThatArrivesBeforeTheSurfaceIsDrawnWhenTheSurfaceIsReady() {
        val d = SceneDelivery()
        assertFalse("no surface yet: the request cannot be made", d.sceneArrived())
        assertTrue("the draw is owed", d.owed)
        assertTrue("the surface is up, so the owed draw is asked for", d.surfaceBecameReady())
        assertFalse("and it is only asked for once", d.owed)
    }

    @Test
    fun aSceneArrivingTwiceBeforeTheSurfaceOnlyOwesOneDraw() {
        val d = SceneDelivery()
        assertFalse(d.sceneArrived())
        assertFalse(d.sceneArrived())
        assertTrue(d.surfaceBecameReady())
        assertFalse("the second handover must not be forgotten either", d.surfaceBecameReady())
    }

    @Test
    fun theSurfaceComingUpWithNoSceneOwesNothing() {
        val d = SceneDelivery()
        assertFalse("no scene was handed over, so nothing to draw", d.surfaceBecameReady())
        assertFalse(d.owed)
    }
}
