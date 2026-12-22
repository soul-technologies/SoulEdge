package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.Surface
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.ui.SceneBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What a drag costs. The 3D scene is one triangle list rebuilt when the shapes move,
 * so the rebuild is the frame cost of dragging a shape. This measures it on the build
 * machine; his phone is slower, and the report says by how much we do not know.
 */
class FrameCostTest {

    private fun project(count: Int): Project {
        val rooms = (0 until count).map { i ->
            Room(
                id = "r$i",
                name = "شكل $i",
                type = if (i % 4 == 3) WorkType.LINING_WALL else WorkType.FLAT_CEILING,
                shape = when (i % 6) {
                    1 -> ShapeKind.CIRCLE
                    2 -> ShapeKind.ARC
                    3 -> ShapeKind.STEPPED
                    5 -> ShapeKind.TRIANGLE
                    else -> ShapeKind.RECT
                },
                surface = if (i % 4 == 3) Surface.WALL else Surface.CEILING,
                lengthCm = 400 + i * 10,
                widthCm = 300,
                heightCm = 280,
                xCm = (i % 5) * 500,
                yCm = (i / 5) * 450
            )
        }
        return Project(id = "p", name = "perf", rooms = rooms)
    }

    @Test
    fun aDragRebuildsTheSceneInsideOneFrame() {
        val p = project(20)
        // Warm the JIT first, the way a real drag would.
        repeat(20) { SceneBuilder.build(p) }
        val runs = 60
        val start = System.nanoTime()
        repeat(runs) { SceneBuilder.build(p) }
        val ms = (System.nanoTime() - start) / runs.toDouble() / 1_000_000.0
        println("SCENE_BUILD_MS_20_SHAPES=$ms")
        // One frame at 60 fps is 16.7 ms. The rebuild has to leave room for the draw.
        assertEquals(true, ms < 8.0)
    }

    @Test
    fun aBigJobStillFitsInAFrame() {
        val p = project(60)
        repeat(10) { SceneBuilder.build(p) }
        val runs = 30
        val start = System.nanoTime()
        repeat(runs) { SceneBuilder.build(p) }
        val ms = (System.nanoTime() - start) / runs.toDouble() / 1_000_000.0
        println("SCENE_BUILD_MS_60_SHAPES=$ms")
        assertEquals(true, ms < 25.0)
    }
}
