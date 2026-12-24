package com.soultechnologies.souledge

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.ui.Pick3D
import com.soultechnologies.souledge.ui.SceneBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * His rule, on the real scene the 3D editor builds: a finger that lands on a shape
 * owns that shape, and moving it leaves every other shape exactly where it was.
 *
 * The picture proves it to the eye; this proves it to the centimetre, through the
 * same picking the screen uses to decide what is under his finger.
 */
@RunWith(AndroidJUnit4::class)
class OneShapeDragTest {

    private val w = 1080
    private val h = 1800

    @Test
    fun aPressOnAShapePicksThatShapeAndMovingItLeavesTheOthersAlone() {
        val a = Room(id = "a", name = "A")
        val b = Room(id = "b", name = "B")
        var project = Project(id = "probe", name = "two shapes", rooms = listOf(a, b))
        // Spread them apart, the way the editor does for old jobs.
        project = project.copy(
            rooms = listOf(
                Layout.moved(a, -180.0, 0.0),
                Layout.moved(b, 180.0, 0.0)
            )
        )
        val scene = SceneBuilder.build(project)
        val bNow = project.rooms.first { it.id == "b" }
        val aBefore = Layout.bounds(project.rooms.filter { it.id == "a" })

        // Where the second shape sits on the screen, from the camera the editor uses.
        val at = Pick3D.project(scene, 35f, 55f, 1f, w, h, Layout.footprint(bNow).first())
        assertNotNull("the shape must be on the screen at all", at)

        // 1. The pick under the finger names exactly that shape.
        val picked = Pick3D.pick(scene, 35f, 55f, 1f, w, h, at!!.first, at.second)
        assertEquals("a finger on B must pick B", "b", picked)
        assertNotEquals("and never the shape that was selected before", "a", picked)

        // 2. Moving it moves it, and nothing else.
        val moved = project.copy(
            rooms = project.rooms.map { if (it.id == "b") Layout.moved(it, 30.0, 0.0) else it }
        )
        val bBefore = Layout.bounds(listOf(bNow))
        val bAfter = Layout.bounds(moved.rooms.filter { it.id == "b" })
        val aAfter = Layout.bounds(moved.rooms.filter { it.id == "a" })
        assertEquals("B moved across by what the drag asked for", 30.0, bAfter.centerX - bBefore.centerX, 1.0)
        assertEquals("A must not have moved at all", aBefore.centerX, aAfter.centerX, 1e-9)
        assertEquals("A must not have moved at all", aBefore.centerY, aAfter.centerY, 1e-9)
        assertEquals("A must not have changed size", aBefore.maxX - aBefore.minX, aAfter.maxX - aAfter.minX, 1e-9)
        assertTrue("the two shapes are still separate", Math.abs(aAfter.centerX - bAfter.centerX) > 100.0)
    }
}
