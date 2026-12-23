package com.soultechnologies.souledge

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.soultechnologies.souledge.core.Backdrop
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.CutPiece
import com.soultechnologies.souledge.core.EditStep
import com.soultechnologies.souledge.core.History
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.LedSpec
import com.soultechnologies.souledge.core.Obstacle
import com.soultechnologies.souledge.core.Opening
import com.soultechnologies.souledge.core.Prices
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.ProjectNote
import com.soultechnologies.souledge.core.ProjectPhoto
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.Scaling
import com.soultechnologies.souledge.core.ShapeKind
import com.soultechnologies.souledge.core.Template
import com.soultechnologies.souledge.core.Templates
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.data.Store
import com.soultechnologies.souledge.ui.Lang
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

sealed interface Dest {
    data object Home : Dest
    data class Room(val index: Int) : Dest
    data object Project : Dest
    data object Prices : Dest
    data object About : Dest
    data object Draw : Dest
    data object Quote : Dest
    data object Editor : Dest
    data object ThreeD : Dest
    data object Projects : Dest
    data object Templates : Dest
    data object Cutting : Dest
    data object Client : Dest
    data object PhotoView : Dest
    data object Diagnostics : Dest
}

class AppState(val store: Store) {
    var prices by mutableStateOf(
        if (store.hasPrices()) store.loadPrices()
        else com.soultechnologies.souledge.core.StarterPrices.prices()
    )
    var projects by mutableStateOf(store.loadProjects())
    var lang by mutableStateOf(if (store.loadLang() == "en") Lang.EN else Lang.AR)
    /**
     * Site mode: every control and every label bigger, for a phone held at arm's
     * length in the sun. It is one switch, it stays on until he turns it off, and it
     * changes nothing about his numbers.
     */
    var siteMode by mutableStateOf(store.loadSiteMode())

    fun turnSiteMode(on: Boolean) {
        siteMode = on
        store.saveSiteMode(on)
    }

    // ---------- the guide ----------

    /**
     * The walkthrough runs until he stops it, and it is remembered: an app that
     * covered his screen on every launch would be in the way of the man who already
     * knows the job.
     */
    var guideOn by mutableStateOf(store.loadGuideOn())

    var guideSound by mutableStateOf(store.loadGuideSound())

    /** The steps he has done, by milestone name. */
    var guideDone by mutableStateOf(store.loadGuideDone())

    val guideStep: com.soultechnologies.souledge.core.GuideStep?
        get() = com.soultechnologies.souledge.core.Guide.current(guideDone)

    val guideNumber: Int
        get() = com.soultechnologies.souledge.core.Guide.number(guideDone)

    fun startGuide() {
        guideOn = true
        store.saveGuideOn(true)
    }

    fun stopGuide() {
        guideOn = false
        store.saveGuideOn(false)
    }

    fun turnGuideSound(on: Boolean) {
        guideSound = on
        store.saveGuideSound(on)
    }

    /** Start over from an empty screen, on purpose. */
    fun restartGuide() {
        guideDone = emptySet()
        store.saveGuideDone(emptySet())
        startGuide()
    }

    /**
     * Records that he really did the thing. This is the only way a step moves
     * forward: there is no timer and no "next" button, so the guide cannot tell him
     * he learned something he did not do.
     */
    fun markGuide(m: com.soultechnologies.souledge.core.GuideMilestone) {
        val next = com.soultechnologies.souledge.core.Guide.mark(guideDone, m)
        if (next != guideDone) {
            guideDone = next
            store.saveGuideDone(next)
        }
    }

    init {
        // The guide introduces itself once in the app's life, on the very first run.
        // After that it is a button in About, so a man who already knows the app is
        // never stopped by it again.
        if (!store.hasShownGuide()) {
            guideOn = true
            store.saveGuideOn(true)
            store.markGuideShown()
        }
    }

    var working by mutableStateOf<Project?>(null)

    /** The changes to the open job, newest last. Not saved to disk: it is a session thing. */
    var history by mutableStateOf<List<EditStep>>(emptyList())

    /** Pieces he typed himself on the cutting screen, per shape. */
    var extraPieces by mutableStateOf<Map<String, List<CutPiece>>>(emptyMap())

    /** Where the open job was when a finger started dragging a shape. */
    private var dragStart: Project? = null

    fun updateLang(l: Lang) {
        lang = l
        store.saveLang(if (l == Lang.EN) "en" else "ar")
    }

    fun updatePrices(p: Prices) {
        prices = p
        store.savePrices(p)
        markGuide(com.soultechnologies.souledge.core.GuideMilestone.PRICES)
    }

    /** His own materials, kept across app updates. */
    var customMaterials by mutableStateOf(store.loadCustomMaterials())

    /** Everything he can price: the built-in list and his own. */
    val materials: List<com.soultechnologies.souledge.core.MaterialInfo>
        get() = com.soultechnologies.souledge.core.Materials.allWith(customMaterials)

    /**
     * Adds a material he buys that the app does not know about, with its unit and
     * its price. It keeps the same key forever, so his jobs keep their prices.
     */
    fun addCustomMaterial(name: String, unit: String, price: Double) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val key = "custom-" + System.currentTimeMillis()
        val list = customMaterials + com.soultechnologies.souledge.core.CustomMaterial(
            key = key,
            nameAr = clean,
            nameEn = clean,
            unitAr = unit.ifBlank { "قطعة" },
            unitEn = unit.ifBlank { "pc" }
        )
        customMaterials = list
        store.saveCustomMaterials(list)
        if (price > 0.0) updatePrices(prices.with(key, price))
    }

    fun removeCustomMaterial(key: String) {
        val list = customMaterials.filter { it.key != key }
        customMaterials = list
        store.saveCustomMaterials(list)
    }

    /** One tap: drop the starter list and start from blank, his own numbers only. */
    fun clearStarterPrices() {
        updatePrices(Prices(map = emptyMap(), marginPercent = prices.marginPercent, starter = false))
    }

    // ---------- the open job ----------

    fun setProject(p: Project) {
        working = p
        val list = projects.toMutableList()
        val i = list.indexOfFirst { it.id == p.id }
        if (i >= 0) list[i] = p else list.add(0, p)
        projects = list
        store.saveProjects(list)
    }

    /**
     * One change, recorded as one line in the log. Every edit on the job goes
     * through here, so the log and the drawing can never disagree.
     */
    fun change(labelAr: String, labelEn: String, next: (Project) -> Project) {
        val p = working ?: return
        val after = next(p)
        if (after == p) return
        setProject(after)
        history = History.add(history, EditStep(
            id = "e-" + System.currentTimeMillis() + "-" + history.size,
            labelAr = labelAr,
            labelEn = labelEn,
            before = p,
            after = after
        ))
    }

    fun revertStep(stepId: String) {
        val p = working ?: return
        val step = history.firstOrNull { it.id == stepId } ?: return
        if (step.undone) return
        val back = History.revert(p, step)
        setProject(back)
        history = history.map { if (it.id == stepId) it.copy(undone = true) else it }
    }

    fun reapplyStep(stepId: String) {
        val p = working ?: return
        val step = history.firstOrNull { it.id == stepId } ?: return
        if (!step.undone) return
        val again = History.reapply(p, step)
        setProject(again)
        history = history.map { if (it.id == stepId) it.copy(undone = false) else it }
    }

    fun clearHistory() {
        history = emptyList()
    }

    fun updateRoom(index: Int, room: Room) {
        val p = working ?: return
        val old = p.rooms.getOrNull(index) ?: return
        // Typed numbers and a dragged outline stay one thing: when he types a new
        // length or width on a shape he edited by hand, the outline follows it.
        val fitted = if (room.outline != null && room.outline.size >= 3 &&
            (old.lengthCm != room.lengthCm || old.widthCm != room.widthCm)
        ) {
            room.copy(
                outline = Room.outlineScaledTo(room.outline!!, room.lengthCm.toDouble(), room.widthCm.toDouble())
            )
        } else {
            room
        }
        updateRoomRaw(index, fitted)
    }

    private fun updateRoomRaw(index: Int, room: Room) {
        val p = working ?: return
        val old = p.rooms.getOrNull(index) ?: return
        val label = shapeLabel(room)
        change("تعديل $label", "Edit $label") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room
            pr.copy(rooms = rooms)
        }
        if (old.type != room.type) { /* the type change is its own line */ }
    }

    private fun shapeLabel(r: Room): String = r.name.ifBlank { "شكل" }

    /** A ceiling in the job ticks the ceiling step, a cove ticks the spot line. */
    private fun guideForType(type: WorkType) {
        when (type) {
            WorkType.FLAT_CEILING -> markGuide(com.soultechnologies.souledge.core.GuideMilestone.CEILING)
            WorkType.LIGHT_COVE -> markGuide(com.soultechnologies.souledge.core.GuideMilestone.SPOT_LINE)
            else -> Unit
        }
    }

    /** Adds one shape to the project, set down clear of everything already there. */
    fun addRoom(type: WorkType = WorkType.FLAT_CEILING, shape: ShapeKind = ShapeKind.RECT) {
        val p = working ?: return
        val n = p.rooms.size + 1
        val base = Room(
            id = "room-" + System.currentTimeMillis(),
            name = "شكل $n",
            type = type,
            shape = shape,
            surface = com.soultechnologies.souledge.core.surfaceFor(type)
        )
        val fresh = base.copy(wastePercent = Room.defaultWaste(type))
        guideForType(type)
        val spot = Layout.placeNew(p.rooms, Layout.localSize(fresh).first, Layout.localSize(fresh).second)
        val room = fresh.copy(xCm = Math.round(spot.xCm).toInt(), yCm = Math.round(spot.yCm).toInt())
        change("إضافة ${shapeLabel(room)}", "Add a shape") { pr -> pr.copy(rooms = pr.rooms + room) }
    }

    /**
     * Cuts a shape in two along a line through it, and keeps both pieces.
     *
     * The two pieces are cut from his own outline, so their areas add back to the
     * shape he had: nothing is invented and nothing is lost. If the cut misses the
     * shape, or the geometry refuses, he keeps his shape whole rather than getting
     * half of it in his price.
     */
    fun splitRoom(index: Int, vertical: Boolean) {
        val p = working ?: return
        val r = p.rooms.getOrNull(index) ?: return
        val outline = com.soultechnologies.souledge.core.Shapes.outline(r)
        if (outline.size < 3) return
        val b = com.soultechnologies.souledge.core.ShapeOps.box(outline)
        val p1 = if (vertical) {
            com.soultechnologies.souledge.core.Pt((b.minX + b.maxX) / 2.0, b.minY - 10.0)
        } else {
            com.soultechnologies.souledge.core.Pt(b.minX - 10.0, (b.minY + b.maxY) / 2.0)
        }
        val p2 = if (vertical) {
            com.soultechnologies.souledge.core.Pt((b.minX + b.maxX) / 2.0, b.maxY + 10.0)
        } else {
            com.soultechnologies.souledge.core.Pt(b.maxX + 10.0, (b.minY + b.maxY) / 2.0)
        }
        val pieces = com.soultechnologies.souledge.core.ShapeOps.split(outline, p1, p2)
        if (pieces.size < 2) return
        val made = pieces.mapIndexed { i, piece ->
            r.copy(
                id = r.id + "-" + (i + 1) + "-" + System.currentTimeMillis(),
                name = (if (r.name.isBlank()) "" else r.name + " ") + (i + 1),
                outline = piece,
                shape = ShapeKind.POLY
            )
        }
        change("قسم الشكل", "Split the shape") { pr ->
            val rooms = pr.rooms.toMutableList()
            rooms.removeAt(index)
            rooms.addAll(index, made)
            pr.copy(rooms = rooms)
        }
    }

    /** Copies a shape and puts the copy beside it. */
    fun duplicateRoom(index: Int) {
        val p = working ?: return
        val copy = Layout.duplicated(p.rooms, index) ?: return
        change("نسخ ${shapeLabel(copy)}", "Copy a shape") { pr ->
            val rooms = pr.rooms.toMutableList()
            rooms.add((index + 1).coerceAtMost(rooms.size), copy)
            pr.copy(rooms = rooms)
        }
    }

    /**
     * Repeats one shape in a grid of rows and columns, at the spacing he typed.
     * The shape itself is the first cell; the copies are normal shapes he can edit.
     */
    fun repeatGrid(index: Int, rows: Int, cols: Int, gapXCm: Int, gapYCm: Int) {
        val p = working ?: return
        val src = p.rooms.getOrNull(index) ?: return
        val r = rows.coerceIn(1, 20)
        val c = cols.coerceIn(1, 20)
        if (r * c <= 1) return
        val (w, h) = Layout.localSize(src)
        val stamp = System.currentTimeMillis()
        val made = ArrayList<Room>()
        for (row in 0 until r) {
            for (col in 0 until c) {
                if (row == 0 && col == 0) continue
                val x = src.xCm + col * (w + gapXCm)
                val y = src.yCm + row * (h + gapYCm)
                val dxi = Math.round(x).toInt() - src.xCm
                val dyi = Math.round(y).toInt() - src.yCm
                made.add(
                    src.copy(
                        id = src.id + "-g" + stamp + "-$row$col",
                        name = shapeLabel(src) + " $row-$col",
                        xCm = src.xCm + dxi,
                        yCm = src.yCm + dyi,
                        parentId = null,
                        // The copy's columns move with the copy.
                        obstacles = src.obstacles.map {
                            it.copy(id = it.id + "-$row$col", xCm = it.xCm + dxi, yCm = it.yCm + dyi)
                        },
                        openings = src.openings.map { it.copy(id = it.id + "-$row$col") }
                    )
                )
            }
        }
        change("تكرار ${shapeLabel(src)} ${r}×${c}", "Repeat a shape ${r}×${c}") { pr ->
            pr.copy(rooms = pr.rooms + made)
        }
    }

    /** His own shapes, kept to be used again in another job. */
    var shapeTemplates by mutableStateOf(store.loadShapeTemplates())

    /**
     * Keeps the shape he has open as his own template: the same outline, type, sizes
     * and details, so the next job starts from his shape instead of from a box.
     */
    fun saveShapeAsTemplate(room: Room) {
        val t = Project(
            id = "tpl-" + System.currentTimeMillis(),
            name = room.name.ifBlank { shapeLabel(room) },
            rooms = listOf(room.copy(id = "tpl-room", parentId = null, xCm = 0, yCm = 0))
        )
        shapeTemplates = shapeTemplates + t
        store.saveShapeTemplates(shapeTemplates)
        note("اتحفظ الشكل كقالب: " + t.name, "Saved as a template: " + t.name)
    }

    /** Adds a shape he described in words, once he has seen and confirmed it. */
    fun addSpokenRoom(room: Room) {
        val p = working ?: return
        val spot = Layout.placeNew(p.rooms, Layout.localSize(room).first, Layout.localSize(room).second)
        val placed = room.copy(
            id = "room-" + System.currentTimeMillis(),
            xCm = Math.round(spot.xCm).toInt(),
            yCm = Math.round(spot.yCm).toInt()
        )
        change("شكل بالكلام", "A shape from words") { pr -> pr.copy(rooms = pr.rooms + placed) }
        note("اتحط الشكل: " + shapeLabel(placed), "Shape added: " + shapeLabel(placed))
        markGuide(com.soultechnologies.souledge.core.GuideMilestone.ROOM_BY_WORDS)
        guideForType(placed.type)
    }

    /** Puts a saved shape into the job he is working on, ready to move and edit. */
    fun insertShapeTemplate(templateId: String) {
        val p = working ?: return
        val t = shapeTemplates.firstOrNull { it.id == templateId } ?: return
        val src = t.rooms.firstOrNull() ?: return
        val stamp = System.currentTimeMillis()
        val fresh = src.copy(
            id = "room-" + stamp,
            name = t.name,
            xCm = 0,
            yCm = 0,
            parentId = null
        )
        val spot = Layout.placeNew(p.rooms, Layout.localSize(fresh).first, Layout.localSize(fresh).second)
        val placed = fresh.copy(xCm = Math.round(spot.xCm).toInt(), yCm = Math.round(spot.yCm).toInt())
        change("قالب " + t.name, "A template: " + t.name) { pr -> pr.copy(rooms = pr.rooms + placed) }
        note("اتحط القالب: " + t.name, "Template placed: " + t.name)
    }

    fun deleteShapeTemplate(templateId: String) {
        shapeTemplates = shapeTemplates.filterNot { it.id == templateId }
        store.saveShapeTemplates(shapeTemplates)
    }

    /** A short line for the screen: what just happened, in his words. */
    var noteAr by mutableStateOf<String?>(null)
    var noteEn by mutableStateOf<String?>(null)

    private fun note(ar: String, en: String) {
        noteAr = ar
        noteEn = en
    }

    /**
     * Joins the shape he picked with the one it sits on, or takes that one out of it.
     *
     * The pair is the picked shape and the neighbour it overlaps most: no second
     * selection to make, and no guessing at a shape across the room. The result
     * replaces both shapes, so the areas cannot be counted twice - and when the
     * geometry refuses to close the boundary he is told to nudge the shape and keeps
     * what he had.
     */
    fun combineWithNeighbour(index: Int, subtract: Boolean) {
        val p = working ?: return
        val a = p.rooms.getOrNull(index) ?: return
        val aPts = com.soultechnologies.souledge.core.Shapes.outline(a)
        if (aPts.size < 3) return
        val areaA = com.soultechnologies.souledge.core.ShapeOps.area(aPts)
        // The neighbour it sits on: the one whose overlap with it is largest.
        var bestIndex = -1
        var bestOverlap = 1.0
        p.rooms.forEachIndexed { i, other ->
            if (i == index) return@forEachIndexed
            val bPts = com.soultechnologies.souledge.core.Shapes.outline(other)
            if (bPts.size < 3) return@forEachIndexed
            val areaB = com.soultechnologies.souledge.core.ShapeOps.area(bPts)
            val joined = com.soultechnologies.souledge.core.ShapeOps.combine(aPts, bPts, subtract = false)
            if (joined.refused) return@forEachIndexed
            val overlap = areaA + areaB - joined.areaCm2
            if (overlap > bestOverlap) {
                bestOverlap = overlap
                bestIndex = i
            }
        }
        if (bestIndex < 0) {
            note(
                "الشكل ده مش راكب على أي شكل تاني. حرّكه فوق الشكل اللي عايز تضمه أو تطرحه منه.",
                "This shape does not sit on another one. Move it over the shape you want to join or subtract."
            )
            return
        }
        val b = p.rooms[bestIndex]
        val out = com.soultechnologies.souledge.core.ShapeOps.combine(
            aPts,
            com.soultechnologies.souledge.core.Shapes.outline(b),
            subtract = subtract
        )
        if (out.refused || out.rings.isEmpty()) {
            note(
                "الحساب مش عارف يقفل الحدود. حرّك الشكل شوية وجرّب تاني.",
                "The geometry could not close the boundary. Nudge the shape and try again."
            )
            return
        }
        val stamp = System.currentTimeMillis()
        val made = out.rings.mapIndexed { i, ring ->
            a.copy(
                id = a.id + (if (subtract) "-s" else "-u") + stamp + "-" + i,
                name = (if (a.name.isBlank()) shapeLabel(a) else a.name) + (if (i == 0) "" else " " + (i + 1)),
                outline = ring,
                shape = ShapeKind.POLY
            )
        }
        change(
            if (subtract) "طرح شكل من شكل" else "ضم شكلين",
            if (subtract) "Subtract a shape" else "Join two shapes"
        ) { pr ->
            val rooms = pr.rooms.toMutableList()
            val drop = listOf(index, bestIndex).sortedDescending()
            drop.forEach { if (it in rooms.indices) rooms.removeAt(it) }
            rooms.addAll(made)
            pr.copy(rooms = rooms)
        }
        note(
            if (subtract) "اتطرح الشكل، والمساحة بقت " + com.soultechnologies.souledge.core.Fmt.n1(out.areaCm2 / 10000.0) + " م²"
            else "اتضم الشكلين، والمساحة بقت " + com.soultechnologies.souledge.core.Fmt.n1(out.areaCm2 / 10000.0) + " م²",
            if (subtract) "Subtracted. The area is now " + com.soultechnologies.souledge.core.Fmt.n1(out.areaCm2 / 10000.0) + " m²"
            else "Joined. The area is now " + com.soultechnologies.souledge.core.Fmt.n1(out.areaCm2 / 10000.0) + " m²"
        )
    }

    /**
     * Copies one shape [count] times, spread evenly across [spanCm] along the plan.
     * The gaps come out equal by arithmetic, not by eye, so a row of spots is even
     * whatever he typed for the span.
     */
    fun repeatEvenly(index: Int, count: Int, spanCm: Int) {
        val p = working ?: return
        val src = p.rooms.getOrNull(index) ?: return
        val n = count.coerceIn(2, 20)
        val span = spanCm.coerceAtLeast(10)
        val pts = com.soultechnologies.souledge.core.ShapeOps.evenlyAlong(
            com.soultechnologies.souledge.core.Pt(src.xCm.toDouble(), src.yCm.toDouble()),
            com.soultechnologies.souledge.core.Pt(src.xCm + span.toDouble(), src.yCm.toDouble()),
            n
        )
        if (pts.size < 2) return
        val stamp = System.currentTimeMillis()
        val made = ArrayList<Room>(pts.size - 1)
        pts.drop(1).forEachIndexed { i, at ->
            val dxi = Math.round(at.xCm).toInt() - src.xCm
            val dyi = Math.round(at.yCm).toInt() - src.yCm
            made.add(
                src.copy(
                    id = src.id + "-e" + stamp + "-" + (i + 1),
                    name = shapeLabel(src) + " " + (i + 2),
                    xCm = src.xCm + dxi,
                    yCm = src.yCm + dyi,
                    parentId = null,
                    obstacles = src.obstacles.map {
                        it.copy(id = it.id + "-e$i", xCm = it.xCm + dxi, yCm = it.yCm + dyi)
                    },
                    openings = src.openings.map { it.copy(id = it.id + "-e$i") }
                )
            )
        }
        change("توزيع ${shapeLabel(src)}", "Spread a shape") { pr -> pr.copy(rooms = pr.rooms + made) }
    }

    /**
     * Moves a shape on the plan. The numbers follow the takeoff, not the position,
     * so this only changes where the shape is drawn.
     *
     * While a finger is dragging, the move stays in memory: writing the whole job
     * to disk on every frame would stutter on his phone. [persist] saves it once
     * the finger is lifted.
     */
    fun moveRoomLive(index: Int, dxCm: Double, dyCm: Double) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        if (room.locked) return
        if (dragStart == null) dragStart = p
        val rooms = p.rooms.toMutableList()
        rooms[index] = Layout.moved(room, dxCm, dyCm)
        val moved = p.copy(rooms = rooms)
        working = moved
        val list = projects.toMutableList()
        val i = list.indexOfFirst { it.id == moved.id }
        if (i >= 0) {
            list[i] = moved
            projects = list
        }
    }

    /** Saves the working project after a drag, and lets the plan set the nesting. */
    fun persist() {
        store.saveProjects(projects)
    }

    /**
     * Resizes a shape while a handle is being dragged. Same rule as moving: the
     * screen stays live and the disk waits for the finger to lift.
     */
    fun resizeRoomLive(index: Int, room: Room) {
        val p = working ?: return
        if (p.rooms.getOrNull(index)?.locked == true) return
        if (dragStart == null) dragStart = p
        val rooms = p.rooms.toMutableList()
        if (index !in rooms.indices) return
        rooms[index] = room
        val next = p.copy(rooms = rooms)
        working = next
        val list = projects.toMutableList()
        val i = list.indexOfFirst { it.id == next.id }
        if (i >= 0) {
            list[i] = next
            projects = list
        }
    }

    /** Saves the working project after a drag and re-reads where the shape landed. */
    fun persistMoved(index: Int, labelAr: String = "تحريك", labelEn: String = "Move a shape") {
        val from = dragStart
        // A shape he pulled into a new outline gets the numbers that outline has,
        // so what he dragged and what he reads never disagree.
        working?.rooms?.getOrNull(index)?.let { r ->
            val outline = r.outline
            if (outline != null && outline.size >= 3) {
                val w = Math.round(outline.maxOf { it.xCm }).toInt().coerceAtLeast(1)
                val h = Math.round(outline.maxOf { it.yCm }).toInt().coerceAtLeast(1)
                if (w != r.lengthCm || h != r.widthCm) {
                    val rooms = working!!.rooms.toMutableList()
                    rooms[index] = r.copy(lengthCm = w, widthCm = h)
                    working = working!!.copy(rooms = rooms)
                    projects = projects.map { if (it.id == working!!.id) working!! else it }
                }
            }
        }
        // Nesting is his order, never a side effect of dragging: a shape that lands
        // on another one stays its own shape until he says otherwise from the menu.
        store.saveProjects(projects)
        val after = working
        if (from != null && after != null && from != after) {
            val name = after.rooms.getOrNull(index)?.let { shapeLabel(it) } ?: "شكل"
            history = History.add(history, EditStep(
                id = "e-" + System.currentTimeMillis() + "-" + history.size,
                labelAr = "$labelAr $name",
                labelEn = labelEn,
                before = from,
                after = after
            ))
        }
        dragStart = null
    }

    /** Moves a shape and saves at once, for a single step rather than a drag. */
    fun moveRoom(index: Int, dxCm: Double, dyCm: Double) {
        moveRoomLive(index, dxCm, dyCm)
        persist()
    }

    /** Shapes saved before the editor all sit on top of each other; spread them out once. */
    fun arrangeIfStacked() {
        val p = working ?: return
        val laid = Layout.arrange(p.rooms)
        if (laid != p.rooms) setProject(p.copy(rooms = laid))
    }

    fun removeRoom(index: Int) {
        val p = working ?: return
        val gone = p.rooms.getOrNull(index) ?: return
        change("حذف ${shapeLabel(gone)}", "Delete a shape") { pr ->
            val rooms = pr.rooms.filterIndexed { i, _ -> i != index }
                .map { if (it.parentId == gone.id) it.copy(parentId = null) else it }
            pr.copy(rooms = rooms)
        }
    }

    /** Puts a shape inside another, or takes it out when [parentId] is null. */
    /** Draws this shape over the others. The order on the plan is the order in the list. */
    fun moveToFront(index: Int) {
        val p = working ?: return
        if (index !in p.rooms.indices) return
        val room = p.rooms[index]
        val rest = p.rooms.filterIndexed { i, _ -> i != index }
        change("قدّمت ${shapeLabel(room)}", "Bring to front") { pr ->
            pr.copy(rooms = rest + room)
        }
    }

    fun setParent(index: Int, parentId: String?) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        if (!Calc.canBeParent(p.rooms, room.id, parentId)) return
        change("جوّه ${shapeLabel(room)}", "Nesting") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(parentId = parentId)
            pr.copy(rooms = rooms)
        }
    }

    /** Pulls one corner of a shape to a point on the plan, live under his finger. */
    fun pullCorner(index: Int, corner: Int, at: com.soultechnologies.souledge.core.Pt) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        val pts = (room.outline ?: com.soultechnologies.souledge.core.Shapes.outline(room)).toMutableList()
        if (corner !in pts.indices) return
        pts[corner] = com.soultechnologies.souledge.core.Pt(
            (at.xCm - room.xCm).coerceAtLeast(0.0),
            (at.yCm - room.yCm).coerceAtLeast(0.0)
        )
        resizeRoomLive(index, room.copy(outline = pts))
    }

    /** Bows one side by [deltaCm] more than it was bowed, live under his fingers. */
    fun bendSide(index: Int, side: Int, deltaCm: Double) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        val pts = room.outline ?: com.soultechnologies.souledge.core.Shapes.outline(room)
        if (pts.size < 3) return
        val current = com.soultechnologies.souledge.core.Geometry.bulgeOf(pts, side)
        val next = com.soultechnologies.souledge.core.Geometry.withSideBent(pts, side, current + deltaCm)
        resizeRoomLive(index, room.copy(outline = next))
    }

    /** Locks a shape so a stray finger cannot move it, or unlocks it. */
    fun setLocked(index: Int, locked: Boolean) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change(if (locked) "قفل ${shapeLabel(room)}" else "فتح ${shapeLabel(room)}", "Lock") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(locked = locked)
            pr.copy(rooms = rooms)
        }
    }

    /** Moves a shape by a number of centimetres, one step, ignoring the finger. */
    fun nudge(index: Int, dxCm: Int, dyCm: Int) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        if (room.locked) return
        change("تحريك ${shapeLabel(room)}", "Nudge") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) {
                rooms[index] = room.copy(xCm = room.xCm + dxCm, yCm = room.yCm + dyCm)
            }
            pr.copy(rooms = rooms)
        }
    }

    /** The colour he picked for one shape. Null puts it back to its kind's colour. */
    fun setColor(index: Int, argb: Int?) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("لون ${shapeLabel(room)}", "Colour") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(colorArgb = argb)
            pr.copy(rooms = rooms)
        }
    }

    /** Where the shape sits: floor, ceiling or wall. His choice, per shape. */
    fun setSurface(index: Int, surface: com.soultechnologies.souledge.core.Surface) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("مكان ${shapeLabel(room)}", "Placement") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(surface = surface)
            pr.copy(rooms = rooms)
        }
    }

    /** How far it stands off that surface. His number, and nothing recomputes it. */
    fun setOffset(index: Int, offsetCm: Int) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("مسافة ${shapeLabel(room)}", "Offset") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(offsetCm = max(0, offsetCm))
            pr.copy(rooms = rooms)
        }
    }

    /** Turns it a quarter at a time around its own middle. */
    fun turn(index: Int, degrees: Int) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("لف ${shapeLabel(room)}", "Turn") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) {
                rooms[index] = room.copy(rotDeg = ((room.rotDeg + degrees) % 360 + 360) % 360)
            }
            pr.copy(rooms = rooms)
        }
    }

    /** Flips it around its own middle. */
    fun flip(index: Int) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("قلب ${shapeLabel(room)}", "Flip") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(flip = !room.flip)
            pr.copy(rooms = rooms)
        }
    }

    /** His switch: take this shape's area off the shape around it, or count it on its own. */
    fun setDeduct(index: Int, deduct: Boolean) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("خصم ${shapeLabel(room)}", "Deduction") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(deductFromParent = deduct)
            pr.copy(rooms = rooms)
        }
    }

    /**
     * A new shape drawn inside [parentIndex]: it lands in the middle of the parent
     * with the parent set and the deduction on, so a cove inside a ceiling reads
     * right from the first tap. He can move it, resize it or switch the deduction off.
     */
    fun addRoomInside(parentIndex: Int, type: WorkType, shape: ShapeKind = ShapeKind.RECT) {
        val p = working ?: return
        val parent = p.rooms.getOrNull(parentIndex) ?: return
        val n = p.rooms.size + 1
        val fresh = Room(
            id = "room-" + System.currentTimeMillis(),
            name = "شكل $n",
            type = type,
            shape = shape,
            parentId = parent.id,
            deductFromParent = true,
            surface = com.soultechnologies.souledge.core.surfaceFor(type)
        ).copy(wastePercent = Room.defaultWaste(type))
        val inner = (parent.lengthCm / 2).coerceAtLeast(60)
        val innerW = (parent.widthCm / 2).coerceAtLeast(60)
        val room = fresh.copy(
            lengthCm = inner,
            widthCm = innerW,
            xCm = parent.xCm + (parent.lengthCm - inner) / 2,
            yCm = parent.yCm + (parent.widthCm - innerW) / 2
        )
        change("إضافة ${shapeLabel(room)} جوّه ${shapeLabel(parent)}", "Add a shape inside") { pr ->
            pr.copy(rooms = pr.rooms + room)
        }
    }

    /**
     * After a shape moves, the plan says whether it now sits inside another one.
     * Only the plan decides - he never has to set this by hand - and his own
     * choice of parent is kept while the shape stays inside it.
     */
    fun autoParent(index: Int) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        val current = room.parentId
        if (current != null) {
            val holder = p.rooms.firstOrNull { it.id == current }
            if (holder != null && Layout.inside(room, holder)) return
        }
        val found = Layout.containerFor(p.rooms, index)
        val newParent = if (found >= 0) p.rooms[found].id else null
        if (newParent == current) return
        val rooms = p.rooms.toMutableList()
        rooms[index] = room.copy(parentId = newParent)
        val moved = p.copy(rooms = rooms)
        working = moved
        val list = projects.toMutableList()
        val i = list.indexOfFirst { it.id == moved.id }
        if (i >= 0) {
            list[i] = moved
            projects = list
        }
    }

    // ---------- columns and obstacles ----------

    /** Adds a column or a beam inside a shape. It deducts nothing until he says so. */
    fun addObstacle(index: Int, column: Boolean = true) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        val w = if (column) 40 else 20
        val h = if (column) 40 else 20
        val o = Obstacle(
            id = "ob-" + System.currentTimeMillis(),
            name = if (column) "عمود" else "عائق",
            xCm = room.xCm + max(0, (room.lengthCm - w) / 2),
            yCm = room.yCm + max(0, (room.widthCm - h) / 2),
            wCm = w,
            hCm = h,
            deduct = false,
            column = column
        )
        change("إضافة ${o.name} في ${shapeLabel(room)}", "Add a column") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(obstacles = room.obstacles + o)
            pr.copy(rooms = rooms)
        }
    }

    fun updateObstacle(index: Int, obstacle: Obstacle) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("تعديل ${obstacle.name} في ${shapeLabel(room)}", "Edit an obstacle") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) {
                rooms[index] = room.copy(
                    obstacles = room.obstacles.map { if (it.id == obstacle.id) obstacle else it }
                )
            }
            pr.copy(rooms = rooms)
        }
    }

    /** His switch on one obstacle: its area comes off the ceiling, or it does not. */
    fun setObstacleDeduct(index: Int, obstacleId: String, deduct: Boolean) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        val o = room.obstacles.firstOrNull { it.id == obstacleId } ?: return
        updateObstacle(index, o.copy(deduct = deduct))
    }

    fun removeObstacle(index: Int, obstacleId: String) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("حذف عائق في ${shapeLabel(room)}", "Delete an obstacle") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) {
                rooms[index] = room.copy(obstacles = room.obstacles.filterNot { it.id == obstacleId })
            }
            pr.copy(rooms = rooms)
        }
    }

    // ---------- openings on a wall ----------

    fun addOpening(index: Int, door: Boolean) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        val op = Opening(
            id = "o" + System.currentTimeMillis(),
            widthCm = if (door) 90 else 120,
            heightCm = if (door) 210 else 120,
            door = door,
            offsetCm = 20
        )
        change("إضافة ${if (door) "باب" else "شباك"} في ${shapeLabel(room)}", "Add an opening") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(openings = room.openings + op)
            pr.copy(rooms = rooms)
        }
    }

    fun updateOpening(index: Int, opening: Opening) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("تعديل فتحة في ${shapeLabel(room)}", "Edit an opening") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) {
                rooms[index] = room.copy(openings = room.openings.map { if (it.id == opening.id) opening else it })
            }
            pr.copy(rooms = rooms)
        }
    }

    fun removeOpening(index: Int, openingId: String) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("حذف فتحة في ${shapeLabel(room)}", "Delete an opening") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) {
                rooms[index] = room.copy(openings = room.openings.filterNot { it.id == openingId })
            }
            pr.copy(rooms = rooms)
        }
    }

    // ---------- the light cove's LED ----------

    fun setLed(index: Int, led: LedSpec) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        change("ليد ${shapeLabel(room)}", "Cove LED") { pr ->
            val rooms = pr.rooms.toMutableList()
            if (index in rooms.indices) rooms[index] = room.copy(led = led)
            pr.copy(rooms = rooms)
        }
    }

    /** Puts a warning away for this job. Nothing else changes. */
    fun dismissWarning(id: String) {
        change("إخفاء تنبيه", "Dismiss a warning") { it.copy(dismissedWarnings = it.dismissedWarnings + id) }
    }

    // ---------- drawing in 3D ----------

    /** The shape being drawn in the 3D view, so every tap lands on the same one. */
    var drawRoomId by mutableStateOf<String?>(null)

    /** Starts a shape he draws in 3D: a free outline, corner by corner. */
    fun startDraw3D(type: com.soultechnologies.souledge.core.WorkType, parentId: String? = null) {
        val p = working ?: return
        val n = p.rooms.size + 1
        val room = com.soultechnologies.souledge.core.Room(
            id = "room-" + System.currentTimeMillis(),
            name = "شكل $n",
            type = type,
            shape = com.soultechnologies.souledge.core.ShapeKind.POLY,
            outline = emptyList(),
            // The drawing plane follows the surface he is working on.
            surface = com.soultechnologies.souledge.core.surfaceFor(type),
            // Drawn while a shape is selected, the new piece belongs to that shape,
            // so it sits inside it instead of landing loose on the floor.
            parentId = parentId
        )
        change("رسم في 3D", "Draw in 3D") { it.copy(rooms = it.rooms + room) }
        drawRoomId = room.id
    }

    /** One corner, where his finger met the floor. */
    fun addDrawPoint(xCm: Double, yCm: Double) {
        val p = working ?: return
        val id = drawRoomId ?: return
        val i = p.rooms.indexOfFirst { it.id == id }
        val r = p.rooms.getOrNull(i) ?: return
        val pts = (r.outline ?: emptyList()) + com.soultechnologies.souledge.core.Pt(xCm, yCm)
        change("نقطة", "A corner") { pr ->
            pr.copy(rooms = pr.rooms.toMutableList().also { it[i] = r.copy(outline = pts) })
        }
    }

    /** Takes the last corner back. */
    fun undoDrawPoint() {
        val p = working ?: return
        val id = drawRoomId ?: return
        val i = p.rooms.indexOfFirst { it.id == id }
        val r = p.rooms.getOrNull(i) ?: return
        val pts = r.outline ?: return
        if (pts.isEmpty()) return
        change("مسح نقطة", "Remove a corner") { pr ->
            pr.copy(rooms = pr.rooms.toMutableList().also { it[i] = r.copy(outline = pts.dropLast(1)) })
        }
    }

    /**
     * Ends the drawing. A shape with fewer than three corners is not a shape, so it
     * goes; a finished one keeps his corners and gets the numbers the rest of the
     * app reads.
     */
    fun finishDraw3D() {
        val p = working ?: return
        val id = drawRoomId ?: return
        val i = p.rooms.indexOfFirst { it.id == id }
        val r = p.rooms.getOrNull(i)
        drawRoomId = null
        if (r == null) return
        val pts = r.outline ?: emptyList()
        if (pts.size < 3) {
            change("مسح رسمة ناقصة", "Drop an unfinished shape") { pr ->
                pr.copy(rooms = pr.rooms.filter { it.id != id })
            }
            return
        }
        val w = Math.round(pts.maxOf { it.xCm }).toInt().coerceAtLeast(1)
        val h = Math.round(pts.maxOf { it.yCm }).toInt().coerceAtLeast(1)
        // A shape drawn inside another one belongs to it, the same way a shape
        // dragged inside one does.
        val holderIndex = Layout.containerFor(p.rooms, i)
        val holder = if (holderIndex >= 0) p.rooms[holderIndex].id else null
        change("خلاص", "Done") { pr ->
            pr.copy(rooms = pr.rooms.toMutableList().also { it[i] = r.copy(lengthCm = w, widthCm = h, parentId = holder) })
        }
    }

    // ---------- extra lines he adds himself ----------

    /** Adds a line to the open job: his material, his quantity. */
    fun addExtra(nameAr: String, nameEn: String, unitAr: String, unitEn: String, qty: Int, priceKey: String) {
        val p = working ?: return
        val e = com.soultechnologies.souledge.core.ExtraLine(
            id = "x-" + System.currentTimeMillis(),
            nameAr = nameAr.trim().ifBlank { "بند إضافي" },
            nameEn = nameEn.trim().ifBlank { nameAr.trim().ifBlank { "Extra line" } },
            unitAr = unitAr.ifBlank { "قطعة" },
            unitEn = unitEn.ifBlank { "pc" },
            qty = qty.coerceAtLeast(1),
            priceKey = priceKey
        )
        change("إضافة بند", "Add a line") { it.copy(extras = it.extras + e) }
    }

    fun removeExtra(id: String) {
        change("مسح بند", "Remove a line") { it.copy(extras = it.extras.filter { e -> e.id != id }) }
    }

    // ---------- the customer ----------

    fun setCustomer(name: String? = null, phone: String? = null, address: String? = null) {
        val p = working ?: return
        val next = p.copy(
            customer = name ?: p.customer,
            customerPhone = phone ?: p.customerPhone,
            customerAddress = address ?: p.customerAddress
        )
        if (next == p) return
        change("بيانات العميل", "Customer details") { next }
    }

    fun setMargin(margin: Int) {
        val p = working ?: return
        val m = margin.coerceIn(0, 200)
        change("هامش الربح", "Margin") { it.copy(marginPercent = m) }
    }

    /**
     * His quantity for one line of the buy list. The calculation stays behind it and
     * is never run again on top of his number: what he typed is what gets bought.
     */
    fun overrideLine(key: String, qty: Int) {
        val p = working ?: return
        change("تعديل كمية", "Change a quantity") {
            it.copy(overrides = it.overrides + (key to max(0, qty)))
        }
    }

    /** Back to the calculated quantity, for one line. */
    fun clearOverride(key: String) {
        change("رجوع للحساب", "Back to the calculation") {
            it.copy(overrides = it.overrides - key)
        }
    }

    /** The drawing scale he works at. The quantities never move with it. */
    fun setScaleDenominator(d: Int) {
        change("مقياس الرسم", "Drawing scale") { it.copy(scaleDenominator = d.coerceIn(1, 1000)) }
    }

    fun setPaid(paid: Double) {
        val p = working ?: return
        change("المدفوع من العميل", "Paid by the customer") { it.copy(paid = max(0.0, paid)) }
    }

    // ---------- photos and notes ----------

    fun addPhoto(path: String, caption: String = "") {
        val p = working ?: return
        val photo = ProjectPhoto(id = "ph-" + System.currentTimeMillis(), path = path, caption = caption)
        change("إضافة صورة", "Add a photo") { it.copy(photos = it.photos + photo) }
    }

    fun removePhoto(id: String) {
        val p = working ?: return
        change("حذف صورة", "Delete a photo") { it.copy(photos = it.photos.filterNot { ph -> ph.id == id }) }
    }

    fun addNote(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val p = working ?: return
        val note = ProjectNote(id = "nt-" + System.currentTimeMillis(), text = clean)
        change("إضافة ملاحظة", "Add a note") { it.copy(notes = it.notes + note) }
    }

    fun removeNote(id: String) {
        val p = working ?: return
        change("حذف ملاحظة", "Delete a note") { it.copy(notes = it.notes.filterNot { n -> n.id == id }) }
    }

    // ---------- the photo under the drawing ----------

    fun setBackdrop(backdrop: Backdrop) {
        val p = working ?: return
        change("صورة تحت الرسمة", "A photo under the drawing") { it.copy(backdrop = backdrop) }
    }

    fun clearBackdrop() {
        val p = working ?: return
        if (p.backdrop == null) return
        change("شيل الصورة من تحت الرسمة", "Remove the photo") { it.copy(backdrop = null) }
    }

    /**
     * He marks a length he knows on the photo - a 90 cm door - and everything
     * follows: the photo's scale changes and every shape is multiplied by the same
     * factor, so the plan and the photo agree from then on.
     */
    fun setBackdropScale(axPx: Double, ayPx: Double, bxPx: Double, byPx: Double, knownCm: Double) {
        val p = working ?: return
        val b = p.backdrop ?: return
        val pxDist = hypot(bxPx - axPx, byPx - ayPx)
        if (pxDist < 1.0 || knownCm <= 0.0) return
        val newCmPerPx = knownCm / pxDist
        val old = if (b.cmPerPx > 0.0) b.cmPerPx else Backdrop.GUESS_CM_PER_PX
        val scaled = Scaling.rooms(p.rooms, Scaling.factor(old, newCmPerPx))
        val next = b.copy(
            cmPerPx = newCmPerPx,
            refAX = axPx,
            refAY = ayPx,
            refBX = bxPx,
            refBY = byPx,
            refCm = knownCm
        )
        change("مقياس من الصورة", "Scale from the photo") { it.copy(rooms = scaled, backdrop = next) }
    }

    // ---------- the project itself ----------

    fun renameProject(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val list = projects.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        list[i] = list[i].copy(name = clean)
        projects = list
        if (working?.id == id) working = list[i]
        store.saveProjects(list)
    }

    /** Copies a whole job, its shapes and their nesting, and opens the copy. */
    fun duplicateProject(id: String): Project? {
        val src = projects.firstOrNull { it.id == id } ?: return null
        val stamp = System.currentTimeMillis()
        val map = HashMap<String, String>()
        src.rooms.forEach { map[it.id] = it.id + "-c" + stamp }
        val copy = src.copy(
            id = "p-" + stamp,
            name = src.name + " (نسخة)",
            dateMs = stamp,
            rooms = src.rooms.map { r ->
                r.copy(
                    id = map[r.id] ?: r.id,
                    parentId = r.parentId?.let { map[it] },
                    obstacles = r.obstacles.map { o -> o.copy(id = o.id + "-c") },
                    openings = r.openings.map { o -> o.copy(id = o.id + "-c") }
                )
            }
        )
        val list = projects.toMutableList()
        list.add(0, copy)
        projects = list
        store.saveProjects(list)
        working = copy
        return copy
    }

    fun deleteProject(id: String) {
        val list = projects.filterNot { it.id == id }
        projects = list
        if (working?.id == id) working = null
        store.saveProjects(list)
    }

    fun newProject(name: String = "مشروع جديد"): Project {
        val p = Project(
            id = "p-" + System.currentTimeMillis(),
            name = name,
            rooms = listOf(Room(id = "room-1", name = "شكل 1"))
        )
        setProject(p)
        history = emptyList()
        markGuide(com.soultechnologies.souledge.core.GuideMilestone.PROJECT)
        return p
    }

    /** A new job from a ready layout. Every shape in it is editable like any other. */
    fun newProjectFromTemplate(template: Template): Project {
        val p = Templates.toProject(template)
        setProject(p)
        history = emptyList()
        return p
    }

    /** The backups the phone keeps: newest first, as (time in ms, path). */
    fun backups(): List<Pair<Long, String>> = store.backups()

    /**
     * Puts a backup back. The jobs on the phone are replaced by the ones in the copy,
     * so a day's work comes back exactly as it was when the copy was taken.
     */
    fun restoreBackup(path: String): Boolean {
        val list = store.restore(path) ?: return false
        projects = list
        store.saveProjects(list)
        working = null
        history = emptyList()
        return true
    }

    fun setOverride(key: String, pieces: Int?) {
        val p = working ?: return
        val map = p.overrides.toMutableMap()
        if (pieces == null) map.remove(key) else map[key] = pieces
        change("كمية بيدك", "A quantity by hand") { it.copy(overrides = map) }
    }

    fun openProject(p: Project) {
        working = p
        history = emptyList()
        extraPieces = emptyMap()
    }

    // ---------- cutting ----------

    fun addCutPiece(roomId: String, piece: CutPiece) {
        extraPieces = extraPieces + (roomId to (extraPieces[roomId] ?: emptyList()) + piece)
    }

    fun removeCutPiece(roomId: String, pieceId: String) {
        val left = (extraPieces[roomId] ?: emptyList()).filterNot { it.id == pieceId }
        extraPieces = if (left.isEmpty()) extraPieces - roomId else extraPieces + (roomId to left)
    }

    fun cutPiecesFor(roomId: String): List<CutPiece> = extraPieces[roomId] ?: emptyList()

    /** Whole pounds, rounded the way the quote shows them. */
    fun roundEgp(x: Double): Int = x.roundToInt()
}
