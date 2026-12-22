package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.ui.SceneBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/**
 * A wall drawn in 3D follows his path and nothing else. These pin down the two
 * things that made it a spiked wedge on his phone: a filled cap over a path that
 * crosses itself, and the closing stretch that turned a path into a ring.
 */
class DrawIn3DTest {

    /** A path that crosses itself, like a finger does when it doubles back. */
    private val crossed = listOf(
        Pt(0.0, 0.0), Pt(300.0, 0.0), Pt(0.0, 200.0), Pt(300.0, 200.0), Pt(150.0, -50.0)
    )

    private fun wall(path: List<Pt>) = Room(
        id = "w1",
        name = "حيطة",
        type = WorkType.LINING_WALL,
        shape = ShapeKind.POLY,
        outline = path,
        heightCm = 300
    )

    @Test
    fun aCrossedPathIsNotSimple() {
        assertFalse(Layout.isSimple(crossed))
        assertTrue(Layout.isSimple(listOf(Pt(0.0, 0.0), Pt(300.0, 0.0), Pt(300.0, 200.0), Pt(0.0, 200.0))))
    }

    @Test
    fun aWallDrawnIn3dHasNoCapAcrossItsPath() {
        val scene = SceneBuilder.build(com.soultechnologies.souledge.core.Project(id = "p", name = "p", rooms = listOf(wall(crossed))))
        // No triangle may stretch across the drawing: every triangle of a fence
        // belongs to one stretch of the path, so its longest side is at most the
        // longest stretch plus the strip's width.
        var longestStretch = 0.0
        for (i in 0 until crossed.size - 1) {
            longestStretch = maxOf(
                longestStretch,
                hypot(crossed[i + 1].xCm - crossed[i].xCm, crossed[i + 1].yCm - crossed[i].yCm)
            )
        }
        val limit = longestStretch + 12.0
        val mine = scene.tris.filter { it.roomId == "w1" }
        assertTrue(mine.isNotEmpty())
        mine.forEach { t ->
            // Across the floor, a fence triangle never reaches further than one
            // stretch of his path plus the strip it stands on.
            val xs = (0 until 3).map { t.p[it * 3] }
            val ys = (0 until 3).map { t.p[it * 3 + 1] }
            val span = hypot((xs.max() - xs.min()).toDouble(), (ys.max() - ys.min()).toDouble())
            assertTrue("a triangle reaches $span cm across, wider than any stretch of his path", span <= limit)
        }
    }

    @Test
    fun aWallDrawnIn3dStaysBetweenTheFloorAndItsHeight() {
        val scene = SceneBuilder.build(com.soultechnologies.souledge.core.Project(id = "p", name = "p", rooms = listOf(wall(crossed))))
        scene.tris.forEach { t ->
            for (k in 0 until 3) {
                val z = t.p[k * 3 + 2]
                assertTrue("a corner at $z cm is outside the wall", z >= -0.5f && z <= 300.5f)
            }
        }
    }

    @Test
    fun aClosedRoomStillGetsItsFloorAndSlab() {
        val ceiling = Room(
            id = "c1", type = WorkType.FLAT_CEILING, lengthCm = 400, widthCm = 300, heightCm = 300
        )
        val scene = SceneBuilder.build(com.soultechnologies.souledge.core.Project(id = "p", name = "p", rooms = listOf(ceiling)))
        assertTrue(scene.tris.isNotEmpty())
        // The slab is still filled: a triangle as wide as the room exists.
        val widest = scene.tris.maxOf { t ->
            hypot((t.p[3] - t.p[0]).toDouble(), (t.p[4] - t.p[1]).toDouble())
        }
        assertTrue(widest > 100.0)
    }

    @Test
    fun aCrossedCeilingIsNotFilled() {
        val ceiling = Room(
            id = "c2", type = WorkType.FLAT_CEILING, shape = ShapeKind.POLY,
            outline = crossed, heightCm = 300
        )
        val scene = SceneBuilder.build(com.soultechnologies.souledge.core.Project(id = "p", name = "p", rooms = listOf(ceiling)))
        // His path is drawn as strips along each stretch; no surface is invented
        // across it, so no triangle spans the drawing.
        var longest = 0.0
        for (i in crossed.indices) {
            val a = crossed[i]
            val b = crossed[(i + 1) % crossed.size]
            longest = maxOf(longest, hypot(b.xCm - a.xCm, b.yCm - a.yCm))
        }
        scene.tris.filter { it.roomId == "c2" }.forEach { t ->
            val xs = (0 until 3).map { t.p[it * 3] }
            val ys = (0 until 3).map { t.p[it * 3 + 1] }
            val span = hypot((xs.max() - xs.min()).toDouble(), (ys.max() - ys.min()).toDouble())
            assertTrue("a triangle reaches $span cm across a crossed path", span <= longest + 12.0)
        }
    }

    @Test
    fun aCeilingLiesOnTheGround() {
        val ceiling = Room(
            id = "c3", type = WorkType.FLAT_CEILING, lengthCm = 400, widthCm = 300, heightCm = 300
        )
        val scene = SceneBuilder.build(com.soultechnologies.souledge.core.Project(id = "p", name = "p", rooms = listOf(ceiling)))
        val mine = scene.tris.filter { it.roomId == "c3" }
        assertTrue(mine.isNotEmpty())
        mine.forEach { t ->
            for (k in 0 until 3) {
                val z = t.p[k * 3 + 2]
                // It is a sheet on the floor: from the ground up to one board's
                // thickness, never floating at the room height.
                assertTrue("a ceiling corner sits at $z cm", z >= -0.5f && z <= 12.5f)
            }
        }
    }

    @Test
    fun aCeilingHasNoSecondCopyUnderIt() {
        val ceiling = Room(
            id = "c4", type = WorkType.FLAT_CEILING, lengthCm = 400, widthCm = 300
        )
        val scene = SceneBuilder.build(com.soultechnologies.souledge.core.Project(id = "p", name = "p", rooms = listOf(ceiling)))
        // Every corner of the shape sits either on the ground or on the sheet's top:
        // there is no dim copy lying on the floor under it.
        val stray = scene.tris.filter { it.roomId == "c4" }.count { t ->
            (0 until 3).any { k ->
                val z = t.p[k * 3 + 2]
                z > 0.5f && z < 11.5f
            }
        }
        assertEquals(0, stray)
    }
}
