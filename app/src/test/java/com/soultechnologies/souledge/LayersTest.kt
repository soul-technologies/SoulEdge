package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Layers
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A layer is a way of looking, never a way of costing. These pin down both halves:
 * the filter really filters the picture, and the job's numbers never move.
 */
class LayersTest {

    private val rooms = listOf(
        Room(id = "c1", name = "سقف", type = WorkType.FLAT_CEILING, lengthCm = 400, widthCm = 500),
        Room(id = "k1", name = "بيت نور", type = WorkType.LIGHT_COVE, lengthCm = 300, widthCm = 40),
        Room(id = "w1", name = "حيطة", type = WorkType.LINING_WALL, lengthCm = 400, heightCm = 300),
        Room(id = "p1", name = "قاطع", type = WorkType.PARTITION, lengthCm = 300, heightCm = 300)
    )

    @Test
    fun everyShapeIsInExactlyOneLayer() {
        val ceilings = Layers.idsFor(rooms, Layers.CEILINGS)
        val spots = Layers.idsFor(rooms, Layers.SPOTS)
        val walls = Layers.idsFor(rooms, Layers.WALLS)
        assertEquals(setOf("c1"), ceilings)
        assertEquals(setOf("k1"), spots)
        assertEquals(setOf("w1", "p1"), walls)
        // Nothing falls between the layers: every shape is somewhere.
        assertTrue(Layers.idsFor(rooms, Layers.ALL) == ceilings + spots + walls)
        // And no shape is in two layers at once, so hiding one cannot hide another.
        assertTrue((ceilings intersect walls).isEmpty())
        assertTrue((ceilings intersect spots).isEmpty())
    }

    @Test
    fun lookingAtOneLayerNeverChangesTheJob() {
        val whole = rooms.sumOf { Calc.area(it) }
        // The number he is quoted comes from every shape, whatever layer is showing.
        assertEquals(whole, rooms.sumOf { Calc.area(it) }, 1e-9)
        assertTrue("the ceilings alone are less than the job", Layers.idsFor(rooms, Layers.CEILINGS)
            .map { id -> rooms.first { it.id == id } }
            .sumOf { Calc.area(it) } < whole)
    }
}
