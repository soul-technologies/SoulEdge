package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Pt
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.WALL_THICKNESS_CM
import com.soultechnologies.souledge.core.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The editor's geometry, and the one rule the whole feature rests on: adding
 * shapes to a project never changes how a quantity is worked out.
 */
class LayoutTest {

    private fun ceiling() = Room(id = "a", name = "سقف", lengthCm = 400, widthCm = 500)

    private fun wall() = Room(
        id = "b",
        name = "حيطة",
        type = WorkType.LINING_WALL,
        lengthCm = 400,
        heightCm = 300
    )

    @Test
    fun aCeilingSitsOnThePlanAsItsLengthByItsWidth() {
        val (w, h) = Layout.localSize(ceiling())
        assertEquals(400.0, w, 0.001)
        assertEquals(500.0, h, 0.001)
    }

    @Test
    fun aWallStandsOnThePlanAsItsLengthByItsThickness() {
        val (w, h) = Layout.localSize(wall())
        assertEquals(400.0, w, 0.001)
        assertEquals(WALL_THICKNESS_CM, h, 0.001)
    }

    @Test
    fun aShapeKeepsItsSizeWhenTheEditorMovesIt() {
        val room = ceiling()
        val moved = Layout.moved(room, 120.0, -40.0)
        assertEquals(120, moved.xCm)
        assertEquals(-40, moved.yCm)
        val before = Calc.area(room)
        val after = Calc.area(moved)
        assertEquals(before, after, 1e-9)
    }

    @Test
    fun aNewShapeIsPutDownClearOfTheOthers() {
        val first = ceiling()
        val second = ceiling().copy(id = "c")
        val spot = Layout.placeNew(listOf(first), 400.0, 500.0)
        assertTrue(spot.xCm > 400.0)
        val placed = second.copy(xCm = spot.xCm.toInt(), yCm = spot.yCm.toInt())
        val boxes = listOf(Layout.box(first), Layout.box(placed))
        assertTrue(boxes[0].maxX <= boxes[1].minX)
    }

    @Test
    fun aFingerFindsTheShapeUnderIt() {
        val a = ceiling().copy(xCm = 0, yCm = 0)
        val b = ceiling().copy(id = "c", xCm = 1000, yCm = 0)
        assertEquals(0, Layout.hitTest(listOf(a, b), 200.0, 250.0))
        assertEquals(1, Layout.hitTest(listOf(a, b), 1200.0, 250.0))
        assertEquals(-1, Layout.hitTest(listOf(a, b), 700.0, 250.0))
    }

    @Test
    fun shapesSavedOnTopOfEachOtherAreSpreadOutOnce() {
        val stacked = listOf(ceiling(), ceiling().copy(id = "c"), ceiling().copy(id = "d"))
        val laid = Layout.arrange(stacked)
        assertEquals(3, laid.size)
        val boxes = laid.map { Layout.box(it) }
        for (i in boxes.indices) {
            for (j in i + 1 until boxes.size) {
                val a = boxes[i]
                val b = boxes[j]
                val apart = a.maxX <= b.minX || b.maxX <= a.minX || a.maxY <= b.minY || b.maxY <= a.minY
                assertTrue("shape $i and $j still overlap", apart)
            }
        }
        // Already laid out: nothing moves on the next open.
        assertEquals(laid, Layout.arrange(laid))
    }

    @Test
    fun aCopyLandsBesideTheOriginalAndKeepsItsNumbers() {
        val rooms = listOf(ceiling())
        val copy = Layout.duplicated(rooms, 0)
        assertNotNull(copy)
        copy!!
        assertEquals(Calc.area(rooms[0]), Calc.area(copy), 1e-9)
        assertTrue(Layout.box(copy).minX >= Layout.box(rooms[0]).maxX)
    }

    @Test
    fun triangulationCoversTheWholeShape() {
        // An L, so a fan from the first point would get it wrong.
        val poly = listOf(
            Pt(0.0, 0.0),
            Pt(400.0, 0.0),
            Pt(400.0, 100.0),
            Pt(100.0, 100.0),
            Pt(100.0, 300.0),
            Pt(0.0, 300.0)
        )
        val tris = Layout.triangulate(poly)
        assertEquals(poly.size - 2, tris.size)
        val area = tris.sumOf { t ->
            abs((t[1].xCm - t[0].xCm) * (t[2].yCm - t[0].yCm) - (t[2].xCm - t[0].xCm) * (t[1].yCm - t[0].yCm)) / 2.0
        }
        assertEquals(Calc.polyAreaM2(poly) * 10000.0, area, 0.5)
    }

    @Test
    fun aProjectOfSeveralShapesStillAddsUpToTheSameQuantities() {
        val rooms = listOf(
            ceiling(),
            wall(),
            Room(id = "c", name = "قاطع", type = WorkType.PARTITION, lengthCm = 300, heightCm = 270),
            Room(
                id = "d",
                name = "بيت نور",
                type = WorkType.LIGHT_COVE,
                lengthCm = 300,
                widthCm = 250,
                wastePercent = 15
            )
        )
        val project = Project(id = "p", name = "مشروع", rooms = rooms)
        // The project total is the sum of the shapes, worked out by the takeoff engine.
        val summed = Calc.aggregate(rooms.map { Calc.takeoff(it) })
        val lines = project.lines()
        assertEquals(summed.size, lines.size)
        summed.zip(lines).forEach { (expected, actual) ->
            assertEquals(expected.key, actual.key)
            assertEquals(expected.salePieces, actual.salePieces)
        }
        assertEquals(rooms.sumOf { Calc.area(it) }, project.areaM2, 1e-9)
        // Moving a shape never changes a quantity.
        val nudged = project.copy(rooms = rooms.mapIndexed { i, r -> Layout.moved(r, i * 40.0, i * 25.0) })
        assertEquals(project.areaM2, nudged.areaM2, 1e-9)
        assertEquals(
            project.lines().sumOf { it.salePieces },
            nudged.lines().sumOf { it.salePieces }
        )
    }
}
