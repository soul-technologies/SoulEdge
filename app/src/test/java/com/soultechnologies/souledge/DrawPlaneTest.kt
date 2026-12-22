package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Placement
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.ui.SceneBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Where a corner lands when he draws on a face.
 *
 * The plane he draws on is [SceneBuilder.topOf], the same call that gives the scene
 * the height of the shape's top face. These tests hold the two together: if the plane
 * and the drawn face ever disagree, the corner he places floats off the surface he
 * can see, which is exactly what makes 3D drawing feel wrong.
 */
class DrawPlaneTest {

    private fun square(
        id: String,
        type: WorkType,
        heightCm: Int = 300,
        offsetCm: Int = 0,
        surface: Placement? = null
    ) = Room(
        id = id,
        name = id,
        type = type,
        shape = ShapeKind.RECT,
        lengthCm = 400,
        widthCm = 300,
        heightCm = heightCm,
        offsetCm = offsetCm,
        // A floor piece is a ceiling piece he placed on the floor: the placement is
        // what says so, not the kind of work.
        surface = surface ?: com.soultechnologies.souledge.core.surfaceFor(type)
    )

    /** The highest point the scene actually draws for this shape. */
    private fun drawnTop(project: Project, id: String): Double {
        val scene = SceneBuilder.build(project)
        val mine = scene.tris.filter { it.roomId == id }
        assertTrue("the scene must draw $id", mine.isNotEmpty())
        var top = -1e9
        mine.forEach { t ->
            for (i in 2 until t.p.size step 3) if (t.p[i] > top) top = t.p[i].toDouble()
        }
        return top
    }

    @Test
    fun aCeilingPieceIsDrawnAtItsOwnLevelAndCornersLandThere() {
        val room = square("c1", WorkType.FLAT_CEILING, heightCm = 280, offsetCm = 10)
        val project = Project(id = "p", name = "p", rooms = listOf(room))
        // 280 cm ceiling, dropped 10: the face he works on is at 270.
        assertEquals(270.0, SceneBuilder.topOf(room), 1e-6)
        assertEquals(SceneBuilder.topOf(room), drawnTop(project, "c1"), 1e-6)
    }

    @Test
    fun aFloorPieceIsDrawnAtTheFloor() {
        val room = square("f1", WorkType.FLAT_CEILING, heightCm = 300, surface = Placement.FLOOR)
        val project = Project(id = "p", name = "p", rooms = listOf(room))
        assertEquals(12.0, SceneBuilder.topOf(room), 1e-6)
        assertEquals(SceneBuilder.topOf(room), drawnTop(project, "f1"), 1e-6)
    }

    @Test
    fun drawnInsideACeilingTheCornersLandOnTheParent() {
        val parent = square("p1", WorkType.FLAT_CEILING, heightCm = 300)
        val child = square("k1", WorkType.LIGHT_COVE, heightCm = 300, offsetCm = 20).copy(parentId = "p1")
        val project = Project(id = "p", name = "p", rooms = listOf(parent, child))
        // Inside a ceiling the child sits at its own level: the slab plus its offset.
        assertEquals(32.0, SceneBuilder.topOf(child, parent), 1e-6)
        assertEquals(SceneBuilder.topOf(child, parent), drawnTop(project, "k1"), 1e-6)
    }
}
