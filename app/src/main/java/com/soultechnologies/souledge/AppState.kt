package com.soultechnologies.souledge

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.soultechnologies.souledge.core.Calc
import com.soultechnologies.souledge.core.Layout
import com.soultechnologies.souledge.core.Prices
import com.soultechnologies.souledge.core.Project
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.core.WorkType
import com.soultechnologies.souledge.data.Store
import com.soultechnologies.souledge.ui.Lang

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
}

class AppState(val store: Store) {
    var prices by mutableStateOf(
        if (store.hasPrices()) store.loadPrices()
        else com.soultechnologies.souledge.core.StarterPrices.prices()
    )
    var projects by mutableStateOf(store.loadProjects())
    var lang by mutableStateOf(if (store.loadLang() == "en") Lang.EN else Lang.AR)
    var working by mutableStateOf<Project?>(null)

    fun updateLang(l: Lang) {
        lang = l
        store.saveLang(if (l == Lang.EN) "en" else "ar")
    }

    fun updatePrices(p: Prices) {
        prices = p
        store.savePrices(p)
    }

    /** One tap: drop the starter list and start from blank, his own numbers only. */
    fun clearStarterPrices() {
        updatePrices(Prices(map = emptyMap(), marginPercent = prices.marginPercent, starter = false))
    }

    fun setProject(p: Project) {
        working = p
        val list = projects.toMutableList()
        val i = list.indexOfFirst { it.id == p.id }
        if (i >= 0) list[i] = p else list.add(0, p)
        projects = list
        store.saveProjects(list)
    }

    fun updateRoom(index: Int, room: Room) {
        val p = working ?: return
        val rooms = p.rooms.toMutableList()
        if (index in rooms.indices) rooms[index] = room
        setProject(p.copy(rooms = rooms))
    }

    /** Adds one shape to the project, set down clear of everything already there. */
    fun addRoom(type: WorkType = WorkType.FLAT_CEILING) {
        val p = working ?: return
        val n = p.rooms.size + 1
        val base = Room(id = "room-" + System.currentTimeMillis(), name = "شكل $n", type = type)
        val fresh = base.copy(wastePercent = Room.defaultWaste(type))
        val spot = Layout.placeNew(p.rooms, Layout.localSize(fresh).first, Layout.localSize(fresh).second)
        val room = fresh.copy(xCm = Math.round(spot.xCm).toInt(), yCm = Math.round(spot.yCm).toInt())
        setProject(p.copy(rooms = p.rooms + room))
    }

    /** Copies a shape and puts the copy beside it. */
    fun duplicateRoom(index: Int) {
        val p = working ?: return
        val copy = Layout.duplicated(p.rooms, index) ?: return
        val rooms = p.rooms.toMutableList()
        rooms.add(index + 1, copy)
        setProject(p.copy(rooms = rooms))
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

    /** Saves the working project after a drag and re-reads where the shape landed. */
    fun persistMoved(index: Int) {
        autoParent(index)
        store.saveProjects(projects)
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
        val rooms = p.rooms.filterIndexed { i, _ -> i != index }
            .map { if (it.parentId == gone.id) it.copy(parentId = null) else it }
        setProject(p.copy(rooms = rooms))
    }

    /** Puts a shape inside another, or takes it out when [parentId] is null. */
    fun setParent(index: Int, parentId: String?) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        if (!Calc.canBeParent(p.rooms, room.id, parentId)) return
        val rooms = p.rooms.toMutableList()
        rooms[index] = room.copy(parentId = parentId)
        setProject(p.copy(rooms = rooms))
    }

    /** His switch: take this shape's area off the shape around it, or count it on its own. */
    fun setDeduct(index: Int, deduct: Boolean) {
        val p = working ?: return
        val room = p.rooms.getOrNull(index) ?: return
        val rooms = p.rooms.toMutableList()
        rooms[index] = room.copy(deductFromParent = deduct)
        setProject(p.copy(rooms = rooms))
    }

    /**
     * A new shape drawn inside [parentIndex]: it lands on the parent's corner with
     * the parent set and the deduction on, so a cove inside a ceiling reads right
     * from the first tap. He can move it, resize it or switch the deduction off.
     */
    fun addRoomInside(parentIndex: Int, type: WorkType) {
        val p = working ?: return
        val parent = p.rooms.getOrNull(parentIndex) ?: return
        val n = p.rooms.size + 1
        val fresh = Room(
            id = "room-" + System.currentTimeMillis(),
            name = "شكل $n",
            type = type,
            parentId = parent.id,
            deductFromParent = true
        ).copy(wastePercent = Room.defaultWaste(type))
        val inner = (parent.lengthCm / 2).coerceAtLeast(60)
        val innerW = (parent.widthCm / 2).coerceAtLeast(60)
        val room = fresh.copy(
            lengthCm = inner,
            widthCm = innerW,
            xCm = parent.xCm + (parent.lengthCm - inner) / 2,
            yCm = parent.yCm + (parent.widthCm - innerW) / 2
        )
        setProject(p.copy(rooms = p.rooms + room))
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
                r.copy(id = map[r.id] ?: r.id, parentId = r.parentId?.let { map[it] })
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
        return p
    }

    fun setOverride(key: String, pieces: Int?) {
        val p = working ?: return
        val map = p.overrides.toMutableMap()
        if (pieces == null) map.remove(key) else map[key] = pieces
        setProject(p.copy(overrides = map))
    }

    fun openProject(p: Project) {
        working = p
    }
}
