package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.Surface
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.core.surfaceFor
import com.soultechnologies.souledge.ui.SceneBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Placement is his, per shape: the same shape on the floor, on a ceiling or on a
 * wall, turned and flipped, with his offset - and none of it changes a quantity.
 */
class PlacementTest {

    private val shape = Room(
        id = "s", type = WorkType.FLAT_CEILING, lengthCm = 400, widthCm = 300, heightCm = 300
    )

    private fun zRange(room: Room): Pair<Float, Float> {
        val scene = SceneBuilder.build(Project(id = "p", name = "p", rooms = listOf(room)))
        val zs = scene.tris.filter { it.roomId == "s" }.flatMap { t ->
            (0 until 3).map { k -> t.p[k * 3 + 2] }
        }
        return zs.min() to zs.max()
    }

    @Test
    fun onTheFloorItLiesOnTheFloor() {
        val (lo, hi) = zRange(shape.copy(surface = Surface.FLOOR))
        assertEquals(0.0, lo.toDouble(), 0.6)
        assertEquals(12.0, hi.toDouble(), 0.6)
    }

    @Test
    fun onACeilingItHangsAtItsHeight() {
        val (lo, hi) = zRange(shape.copy(surface = Surface.CEILING))
        assertEquals(288.0, lo.toDouble(), 0.6)
        assertEquals(300.0, hi.toDouble(), 0.6)
    }

    @Test
    fun onAWallItStandsUp() {
        val wall = shape.copy(type = WorkType.LINING_WALL, surface = Surface.WALL)
        val (lo, hi) = zRange(wall)
        assertEquals(0.0, lo.toDouble(), 0.6)
        assertEquals(300.0, hi.toDouble(), 0.6)
    }

    @Test
    fun hisOffsetMovesItAndNothingElse() {
        val (lo, hi) = zRange(shape.copy(surface = Surface.FLOOR, offsetCm = 40))
        assertEquals(40.0, lo.toDouble(), 0.6)
        assertEquals(52.0, hi.toDouble(), 0.6)
        // The quantities do not move with it.
        assertEquals(12.0, Calc.area(shape.copy(surface = Surface.FLOOR, offsetCm = 40)), 1e-9)
    }

    @Test
    fun turningItSwapsItsFootprintAndKeepsItsArea() {
        val turned = shape.copy(rotDeg = 90)
        val b = Layout.box(turned)
        assertEquals(300.0, b.wCm, 0.01)
        assertEquals(400.0, b.hCm, 0.01)
        assertEquals(Calc.area(shape), Calc.area(turned), 1e-9)
    }

    @Test
    fun flippingItMirrorsItAndKeepsItsArea() {
        val flipped = shape.copy(flip = true)
        assertEquals(Calc.area(shape), Calc.area(flipped), 1e-9)
        val a = Layout.box(shape)
        val f = Layout.box(flipped)
        assertEquals(a.wCm, f.wCm, 0.01)
        assertEquals(a.minY, f.minY, 0.01)
    }

    @Test
    fun eachKindStartsOnTheSurfaceItBelongsTo() {
        assertEquals(Surface.CEILING, surfaceFor(WorkType.FLAT_CEILING))
        assertEquals(Surface.CEILING, surfaceFor(WorkType.LIGHT_COVE))
        assertEquals(Surface.WALL, surfaceFor(WorkType.LINING_WALL))
        assertEquals(Surface.WALL, surfaceFor(WorkType.PARTITION))
    }

    @Test
    fun aCeilingPiecePutOnTheFloorIsStillBilledAsACeiling() {
        val onFloor = shape.copy(surface = Surface.FLOOR)
        assertEquals(Calc.area(shape), Calc.area(onFloor), 1e-9)
        assertEquals(Calc.perimeter(shape), Calc.perimeter(onFloor), 1e-9)
        assertTrue(Calc.takeoff(onFloor).lines.isNotEmpty())
    }
}
