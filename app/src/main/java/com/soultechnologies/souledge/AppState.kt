package com.soultechnologies.souledge

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    /** Saves the working project after a drag. */
    fun persist() {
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
        val rooms = p.rooms.toMutableList()
        if (index in rooms.indices) rooms.removeAt(index)
        setProject(p.copy(rooms = rooms))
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
