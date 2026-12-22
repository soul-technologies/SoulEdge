package com.soultechnologies.souledge

import com.soultechnologies.souledge.core.BoardSize
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Cutting
import com.soultechnologies.souledge.core.EditStep
import com.soultechnologies.souledge.core.History
import com.soultechnologies.souledge.core.LedSpec
import com.soultechnologies.souledge.core.Obstacle
import com.soultechnologies.souledge.core.Opening
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.Templates
import com.soultechnologies.souledge.core.WorkType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The thirteen things he chose in 2.2, each one proven on numbers:
 * a column that only counts when he says so, a door drawn on its wall, the LED
 * of a cove, the cutting plan, the change log he picks from, and the templates.
 */
class TwentyTwoTest {

    // ---------- 11. columns and obstacles ----------

    @Test
    fun a_column_counts_nothing_until_he_switches_it_on() {
        val off = Room(
            lengthCm = 500,
            widthCm = 450,
            obstacles = listOf(Obstacle(id = "c", wCm = 40, hCm = 40, deduct = false))
        )
        assertEquals(22.5, Calc.netArea(off, listOf(off)), 1e-9)

        val on = off.copy(obstacles = listOf(Obstacle(id = "c", wCm = 40, hCm = 40, deduct = true)))
        assertEquals(22.5 - 0.16, Calc.netArea(on, listOf(on)), 1e-9)
    }

    @Test
    fun the_formula_shows_the_column_it_took_off() {
        val room = Room(
            lengthCm = 500,
            widthCm = 450,
            obstacles = listOf(Obstacle(id = "c", wCm = 40, hCm = 40, deduct = true))
        )
        val boards = Calc.takeoff(room).line("boards")
        assertNotNull(boards)
        val first = boards!!.steps.first().expr
        assertTrue("the area step reads: $first", first.contains("22.5") && first.contains("0.16"))
    }

    @Test
    fun a_column_moves_with_the_shape_it_sits_in() {
        val room = Room(
            lengthCm = 500,
            widthCm = 450,
            xCm = 100,
            yCm = 100,
            obstacles = listOf(Obstacle(id = "c", xCm = 300, yCm = 300, wCm = 40, hCm = 40))
        )
        val moved = com.soultechnologies.souledge.core.Layout.moved(room, 50.0, -20.0)
        assertEquals(150, moved.xCm)
        assertEquals(80, moved.yCm)
        assertEquals("the column travels with the shape", 350, moved.obstacles[0].xCm)
        assertEquals(280, moved.obstacles[0].yCm)
        assertEquals("its size never changes", 0.16, moved.obstacles[0].areaM2, 1e-9)
    }

    @Test
    fun a_switched_on_column_buys_fewer_boards() {
        val plain = Room(lengthCm = 500, widthCm = 450, wastePercent = 0)
        val withColumn = plain.copy(
            obstacles = listOf(Obstacle(id = "c", wCm = 100, hCm = 100, deduct = true))
        )
        val before = Calc.takeoff(plain).line("boards")!!.salePieces
        val after = Calc.takeoff(withColumn).line("boards")!!.salePieces
        assertTrue("$before then $after", after <= before)
        assertTrue("a 1 m² column has to change something", after < before)
    }

    // ---------- 13. openings drawn on a wall ----------

    @Test
    fun a_door_on_a_wall_takes_its_area_off_and_where_it_sits_does_not_matter() {
        val atStart = Room(
            type = WorkType.LINING_WALL,
            lengthCm = 400,
            heightCm = 300,
            openings = listOf(Opening(id = "d", widthCm = 90, heightCm = 210, offsetCm = 0))
        )
        val inMiddle = atStart.copy(
            openings = listOf(Opening(id = "d", widthCm = 90, heightCm = 210, offsetCm = 150))
        )
        assertEquals(12.0 - 1.89, Calc.area(atStart), 1e-9)
        assertEquals(Calc.area(atStart), Calc.area(inMiddle), 1e-9)
    }

    @Test
    fun the_area_step_names_the_opening() {
        val room = Room(
            type = WorkType.LINING_WALL,
            lengthCm = 400,
            heightCm = 300,
            openings = listOf(Opening(id = "d", widthCm = 90, heightCm = 210))
        )
        val first = Calc.takeoff(room).line("boards")!!.steps.first().expr
        assertTrue("the step reads: $first", first.contains("12") && first.contains("1.89"))
    }

    // ---------- 16. the light cove's LED ----------

    @Test
    fun the_cove_counts_no_led_until_he_turns_it_on() {
        val cove = Room(type = WorkType.LIGHT_COVE, lengthCm = 300, widthCm = 200, wastePercent = 0)
        assertNull(Calc.takeoff(cove).line("led_strip"))
        assertNull(Calc.takeoff(cove).line("led_driver"))
    }

    @Test
    fun the_led_follows_his_watts_and_his_driver() {
        val cove = Room(
            type = WorkType.LIGHT_COVE,
            lengthCm = 300,
            widthCm = 200,
            wastePercent = 0,
            led = LedSpec(enabled = true, stripWPerM = 10.0, driverW = 100.0, rollM = 5.0, sparePercent = 10)
        )
        val t = Calc.takeoff(cove)
        val strip = t.line("led_strip")
        assertNotNull(strip)
        // 10 m round the cove, 10% spare: 11 m, sold in 5 m rolls: 3.
        assertEquals(11.0, strip!!.rawExact, 1e-9)
        assertEquals(3, strip.salePieces)
        val driver = t.line("led_driver")
        assertNotNull(driver)
        // 11 m at 10 W/m = 110 W, one driver carries 100 W, so two.
        assertEquals(2, driver!!.salePieces)
    }

    @Test
    fun his_own_driver_size_changes_the_count() {
        val cove = Room(
            type = WorkType.LIGHT_COVE,
            lengthCm = 300,
            widthCm = 200,
            wastePercent = 0,
            led = LedSpec(enabled = true, stripWPerM = 10.0, driverW = 200.0, rollM = 5.0, sparePercent = 0)
        )
        // 10 m at 10 W/m = 100 W, a 200 W driver carries it: one.
        assertEquals(1, Calc.takeoff(cove).line("led_driver")!!.salePieces)
    }

    // ---------- 15. the cutting plan ----------

    @Test
    fun every_piece_fits_on_its_board_and_none_overlap() {
        val room = Room(lengthCm = 400, widthCm = 500, boardSize = BoardSize.B120x300)
        val proposals = Cutting.proposals(room)
        assertEquals(3, proposals.size)
        proposals.forEach { p ->
            p.boards.forEach { b ->
                b.placed.forEach { piece ->
                    assertTrue(piece.xCm >= -1e-6 && piece.yCm >= -1e-6)
                    assertTrue(piece.xCm + piece.wCm <= b.wCm + 1e-6)
                    assertTrue(piece.yCm + piece.hCm <= b.hCm + 1e-6)
                }
                // no two pieces on one board share a spot
                val list = b.placed
                for (i in list.indices) {
                    for (j in i + 1 until list.size) {
                        val a = list[i]
                        val c = list[j]
                        val apart = a.xCm + a.wCm <= c.xCm + 1e-6 || c.xCm + c.wCm <= a.xCm + 1e-6 ||
                            a.yCm + a.hCm <= c.yCm + 1e-6 || c.yCm + c.hCm <= a.yCm + 1e-6
                        assertTrue("pieces overlap on board ${b.index}", apart)
                    }
                }
            }
            // every piece the shape needs is on a board
            assertEquals(p.piecesM2, p.boards.sumOf { it.piecesM2 }, 1e-6)
        }
    }

    @Test
    fun the_pieces_cover_the_shape_and_the_boards_are_enough() {
        val room = Room(lengthCm = 400, widthCm = 500, boardSize = BoardSize.B120x300)
        val proposals = Cutting.proposals(room)
        proposals.forEach { p ->
            // 4 m x 5 m = 20 m² of pieces, no more and no less
            assertEquals(20.0, p.piecesM2, 0.001)
            val minimum = Math.ceil(20.0 / 3.6).toInt()
            assertTrue("${p.nameAr} uses ${p.count} boards, at least $minimum", p.count >= minimum)
        }
        val fewest = Cutting.fewest(proposals)
        assertNotNull(fewest)
        assertEquals(proposals.minOf { it.count }, fewest!!.count)
    }

    @Test
    fun a_piece_of_his_own_is_cut_with_the_rest() {
        val room = Room(lengthCm = 400, widthCm = 500, boardSize = BoardSize.B120x300)
        val mine = com.soultechnologies.souledge.core.CutPiece("m1", "قطعة", 60.0, 60.0, mine = true)
        val with = Cutting.proposals(room, listOf(mine))
        with.forEach { p ->
            assertTrue(p.pieces.any { it.mine })
        }
    }

    // ---------- 12. undo and redo, one change at a time ----------

    private fun p0() = Project(id = "p", name = "شقة", rooms = listOf(Room(id = "a", name = "A", lengthCm = 400)))

    @Test
    fun undoing_one_change_leaves_the_others_alone() {
        val before = p0()
        val wider = before.copy(rooms = listOf(before.rooms[0].copy(lengthCm = 500)))
        val withSecond = wider.copy(rooms = wider.rooms + Room(id = "b", name = "B"))
        val first = EditStep("1", "عرض", "width", before, wider)
        val second = EditStep("2", "إضافة", "add", wider, withSecond)

        val back = History.revert(withSecond, first)
        assertEquals(400, back.rooms.first { it.id == "a" }.lengthCm)
        assertEquals("the shape added later stays", 2, back.rooms.size)

        val again = History.reapply(back, first)
        assertEquals(500, again.rooms.first { it.id == "a" }.lengthCm)
        assertEquals(2, again.rooms.size)

        val noB = History.revert(withSecond, second)
        assertEquals(1, noB.rooms.size)
        assertEquals("the other change is untouched", 500, noB.rooms.first { it.id == "a" }.lengthCm)
    }

    @Test
    fun a_change_is_merged_when_it_repeats_moments_later() {
        val before = p0()
        val step1 = EditStep("1", "عرض", "width", before, before.copy(rooms = listOf(before.rooms[0].copy(lengthCm = 450))))
        val step2 = EditStep("2", "عرض", "width", step1.after, step1.after.copy(rooms = listOf(before.rooms[0].copy(lengthCm = 500))))
        val list = History.add(History.add(emptyList(), step1), step2)
        assertEquals(1, list.size)
        assertEquals(500, list[0].after.rooms[0].lengthCm)
        assertEquals(400, list[0].before.rooms[0].lengthCm)
    }

    // ---------- 17. the scale from one known length ----------

    @Test
    fun one_known_length_scales_every_measurement() {
        val rooms = listOf(
            Room(id = "a", lengthCm = 400, widthCm = 300, xCm = 100, yCm = 50, dropCm = 20),
            Room(
                id = "b",
                lengthCm = 200,
                widthCm = 100,
                xCm = 0,
                yCm = 0,
                obstacles = listOf(Obstacle(id = "c", xCm = 50, yCm = 40, wCm = 40, hCm = 40)),
                openings = listOf(Opening(id = "d", widthCm = 90, heightCm = 210, offsetCm = 30))
            )
        )
        // The photo says 1 px = 2 cm where it used to read 1 px = 1 cm.
        val k = com.soultechnologies.souledge.core.Scaling.factor(1.0, 2.0)
        assertEquals(2.0, k, 1e-9)
        val scaled = com.soultechnologies.souledge.core.Scaling.rooms(rooms, k)
        assertEquals(800, scaled[0].lengthCm)
        assertEquals(600, scaled[0].widthCm)
        assertEquals(200, scaled[0].xCm)
        assertEquals("the drop is a site decision, not a measurement", 20, scaled[0].dropCm)
        assertEquals(80, scaled[1].obstacles[0].wCm)
        assertEquals(180, scaled[1].openings[0].widthCm)
        assertEquals(60, scaled[1].openings[0].offsetCm)
        assertEquals("the door's height is not a plan measurement", 210, scaled[1].openings[0].heightCm)
    }

    // ---------- the 3D editor: a tap names the shape under it ----------

    @Test
    fun a_tap_in_the_middle_hits_the_shape_and_a_tap_in_the_corner_hits_nothing() {
        val project = Project(
            id = "p",
            name = "j",
            rooms = listOf(Room(id = "ceil", name = "سقف", lengthCm = 400, widthCm = 500))
        )
        val scene = com.soultechnologies.souledge.ui.SceneBuilder.build(project)
        assertTrue("the scene carries its triangles", scene.tris.isNotEmpty())
        val middle = com.soultechnologies.souledge.ui.Pick3D.pick(
            scene, 40f, 28f, 1f, 720, 1200, 360f, 600f
        )
        assertEquals("ceil", middle)
        val corner = com.soultechnologies.souledge.ui.Pick3D.pick(
            scene, 40f, 28f, 1f, 720, 1200, 4f, 4f
        )
        assertNull(corner)
    }

    @Test
    fun hiding_a_shape_leaves_the_others_and_their_framing() {
        val project = Project(
            id = "p",
            name = "j",
            rooms = listOf(
                Room(id = "a", lengthCm = 400, widthCm = 500, xCm = 0, yCm = 0),
                Room(id = "b", lengthCm = 400, widthCm = 500, xCm = 600, yCm = 0)
            )
        )
        val all = com.soultechnologies.souledge.ui.SceneBuilder.build(project)
        val one = com.soultechnologies.souledge.ui.SceneBuilder.build(project, setOf("a"))
        assertTrue(one.tris.all { it.roomId == "a" || it.roomId == "" })
        assertTrue("the visible shape is framed on its own", one.centerX < all.centerX)
        assertEquals("the hidden shape is not in the scene", 0, one.tris.count { it.roomId == "b" })
    }

    // ---------- the shape library: his numbers, exact quantities ----------

    @Test
    fun a_circle_bills_pi_r_squared_and_its_circumference() {
        val circle = Room(id = "c", shape = ShapeKind.CIRCLE, radiusCm = 150, type = WorkType.FLAT_CEILING)
        assertEquals(7.0686, Calc.area(circle), 0.001)
        assertEquals(9.4248, Calc.perimeter(circle), 0.001)
        val poly = com.soultechnologies.souledge.core.Shapes.outline(circle)
        assertEquals(64, poly.size)
        // The plan size is in centimetres: the circle is 2r across.
        assertEquals(300.0, com.soultechnologies.souledge.core.Layout.localSize(circle).first, 0.5)
    }

    @Test
    fun a_triangle_bills_half_base_times_height_and_three_sides() {
        val tri = Room(id = "t", shape = ShapeKind.TRIANGLE, lengthCm = 300, widthCm = 400)
        assertEquals(6.0, Calc.area(tri), 1e-6)
        assertEquals(12.0, Calc.perimeter(tri), 1e-6)
    }

    @Test
    fun a_stepped_shape_bills_the_sum_of_its_steps_not_the_box_around_it() {
        val stepped = Room(
            id = "s",
            shape = ShapeKind.STEPPED,
            stepCount = 3,
            stepWidthCm = 100,
            stepDepthCm = 40
        )
        assertEquals(2.4, Calc.area(stepped), 1e-6)
        val box = com.soultechnologies.souledge.core.Layout.localSize(stepped)
        assertEquals(300.0, box.first, 1e-6)
        assertEquals(120.0, box.second, 1e-6)
        assertTrue(Calc.perimeter(stepped) > 0.0)
        assertEquals(4.0, Calc.area(stepped.copy(stepCount = 4)), 1e-6)
    }

    @Test
    fun an_arc_bills_the_length_along_the_curve_times_his_band_width() {
        val arc = Room(id = "a", shape = ShapeKind.ARC, radiusCm = 200, sweepDeg = 90, widthCm = 30)
        assertEquals(0.9425, Calc.area(arc), 0.001)
        assertEquals(2 * 3.1416 + 0.6, Calc.perimeter(arc), 0.01)
    }

    @Test
    fun a_generated_shape_nests_and_deducts_like_any_other() {
        val ceiling = Room(id = "ceil", lengthCm = 500, widthCm = 500, type = WorkType.FLAT_CEILING)
        val circle = Room(
            id = "circ",
            shape = ShapeKind.CIRCLE,
            radiusCm = 100,
            type = WorkType.FLAT_CEILING,
            parentId = "ceil",
            deductFromParent = true
        )
        val rooms = listOf(ceiling, circle)
        val circleArea = Calc.grossArea(circle)
        assertEquals(3.1416, circleArea, 0.001)
        assertEquals(25.0 - circleArea, Calc.netArea(ceiling, rooms), 0.001)
        assertEquals(1, com.soultechnologies.souledge.core.Layout.hitTestDeep(rooms, 100.0, 100.0))
    }

    // ---------- 20. the mistake caught before the client sees it ----------

    @Test
    fun a_shape_bigger_than_the_one_around_it_is_flagged() {
        val outer = Room(id = "o", name = "سقف", lengthCm = 400, widthCm = 400)
        val inner = Room(
            id = "i",
            name = "بيت نور",
            type = WorkType.LIGHT_COVE,
            lengthCm = 500,
            widthCm = 500,
            parentId = "o"
        )
        val project = Project(id = "p", name = "j", rooms = listOf(outer, inner))
        val w = com.soultechnologies.souledge.core.Sanity.warnings(project, Demo.prices())
        assertTrue(w.any { it.id == "nested-bigger-i" })
        assertEquals("i", w.first { it.id == "nested-bigger-i" }.roomId)
    }

    @Test
    fun an_obstacle_that_eats_its_shape_is_flagged() {
        val room = Room(
            id = "a",
            lengthCm = 200,
            widthCm = 200,
            obstacles = listOf(Obstacle(id = "ob", wCm = 180, hCm = 180, deduct = true))
        )
        val project = Project(id = "p", name = "j", rooms = listOf(room))
        val w = com.soultechnologies.souledge.core.Sanity.warnings(project, Demo.prices())
        assertTrue(w.any { it.id == "obstacle-big-a-ob" })
    }

    @Test
    fun a_short_wall_and_a_missing_price_list_are_flagged_but_nothing_is_blocked() {
        val wall = Room(id = "w", name = "حيطة", type = WorkType.LINING_WALL, lengthCm = 300, heightCm = 150)
        val project = Project(id = "p", name = "j", rooms = listOf(wall))
        val withPrices = com.soultechnologies.souledge.core.Sanity.warnings(project, Demo.prices())
        assertTrue(withPrices.any { it.id == "wall-low-w" })
        assertTrue("a priced job is not flagged for prices", withPrices.none { it.id == "no-prices" })
        val withoutPrices = com.soultechnologies.souledge.core.Sanity.warnings(project, com.soultechnologies.souledge.core.Prices())
        assertTrue(withoutPrices.any { it.id == "no-prices" })
        // The warnings are a list, not a gate: the project still computes.
        assertTrue(project.lines().isNotEmpty())
    }

    @Test
    fun a_sane_job_raises_nothing() {
        val project = Demo.project()
        val w = com.soultechnologies.souledge.core.Sanity.warnings(project, Demo.prices())
        assertEquals(emptyList<com.soultechnologies.souledge.core.Warning>(), w)
    }

    // ---------- 3. ready layouts ----------

    @Test
    fun every_template_is_a_clean_set_of_shapes() {
        assertTrue(Templates.all.isNotEmpty())
        Templates.all.forEach { t ->
            assertTrue("${t.nameAr} has shapes", t.rooms.isNotEmpty())
            assertEquals("${t.nameAr} ids are unique", t.rooms.size, t.rooms.map { it.id }.toSet().size)
            t.rooms.forEach { r ->
                val parent = r.parentId
                if (parent != null) {
                    assertTrue("${t.nameAr}: ${r.name} points at a real parent", t.rooms.any { it.id == parent })
                }
            }
            assertTrue("${t.nameAr} has an area", t.areaM2 > 0.0)
        }
    }

    @Test
    fun a_job_made_from_a_template_gets_its_own_ids() {
        val t = Templates.all.first()
        val project = Templates.toProject(t)
        assertEquals(t.rooms.size, project.rooms.size)
        val oldIds = t.rooms.map { it.id }.toSet()
        assertTrue(project.rooms.none { it.id in oldIds })
        assertTrue(project.rooms.all { it.lengthCm > 0 })
        assertEquals(t.id, project.templateId)
    }

    // ---------- 2. the customer stays with the job ----------

    @Test
    fun the_customer_line_is_the_three_fields_that_are_filled() {
        val p = Project(id = "p", name = "j", customer = "أ. محمود", customerPhone = "0100")
        assertEquals("أ. محمود · 0100", p.customerLine)
        val full = p.copy(customerAddress = "المعادي")
        assertEquals("أ. محمود · 0100 · المعادي", full.customerLine)
    }
}
