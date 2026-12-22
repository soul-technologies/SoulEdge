package com.soultechnologies.souledge.core

/**
 * Where each shape sits on the project plan.
 *
 * This file is only geometry: it says which polygon a shape covers and which
 * shape a finger landed on. It never computes a quantity - every number in the
 * app still comes from [Calc].
 */
const val WALL_THICKNESS_CM = 12.0

/** A rectangle on the plan, in centimetres. */
data class BoxCm(val minX: Double, val minY: Double, val maxX: Double, val maxY: Double) {
    val wCm: Double get() = maxX - minX
    val hCm: Double get() = maxY - minY
    val centerX: Double get() = (minX + maxX) / 2.0
    val centerY: Double get() = (minY + maxY) / 2.0
}

object Layout {

    /** The plan size of one shape, before its position on the project is added. */
    fun localSize(room: Room): Pair<Double, Double> {
        if (room.shape != ShapeKind.POLY && room.shape != ShapeKind.RECT) return Shapes.size(room)
        val outline = room.outline
        if (outline != null && outline.size >= 3) {
            val w = outline.maxOf { it.xCm }
            val h = outline.maxOf { it.yCm }
            return w to h
        }
        return if (room.type.isCeiling) {
            room.lengthCm.toDouble() to room.widthCm.toDouble()
        } else {
            // A wall or a partition stands on the plan as a thin strip: its length
            // by its thickness. Its height is what makes it stand up in the 3D view.
            room.lengthCm.toDouble() to WALL_THICKNESS_CM
        }
    }

    /**
     * The shape's own outline with his turn and his flip applied, around its own
     * middle, so turning a shape never moves it and never changes its area.
     */
    fun placedOutline(room: Room): List<Pt> {
        val base = Shapes.outline(room)
        if (base.isEmpty()) return base
        val cx = (base.minOf { it.xCm } + base.maxOf { it.xCm }) / 2.0
        val cy = (base.minOf { it.yCm } + base.maxOf { it.yCm }) / 2.0
        val turns = ((room.rotDeg % 360) + 360) % 360
        return base.map { p ->
            var dx = p.xCm - cx
            var dy = p.yCm - cy
            if (room.flip) dx = -dx
            repeat(turns / 90) {
                val t = dx
                dx = -dy
                dy = t
            }
            Pt(dx + cx, dy + cy)
        }
    }

    /**
     * The outline this shape covers on the project plan, position included, with
     * his turn and his flip applied. Everything downstream - the plan, the 3D, the
     * hit test, the cutting plan - reads this one outline.
     */
    fun footprint(room: Room): List<Pt> {
        val dx = room.xCm.toDouble()
        val dy = room.yCm.toDouble()
        val local = placedOutline(room)
        if (local.size >= 3) return local.map { Pt(it.xCm + dx, it.yCm + dy) }
        val (w, h) = localSize(room)
        return listOf(
            Pt(dx, dy),
            Pt(dx + w, dy),
            Pt(dx + w, dy + h),
            Pt(dx, dy + h)
        )
    }

    fun box(room: Room): BoxCm {
        val poly = footprint(room)
        return BoxCm(
            poly.minOf { it.xCm },
            poly.minOf { it.yCm },
            poly.maxOf { it.xCm },
            poly.maxOf { it.yCm }
        )
    }

    /** What a photo covers on the plan, in centimetres, or null when there is no photo. */
    fun photoBox(b: Backdrop?): BoxCm? {
        if (b == null || b.pixelWidth <= 0 || b.pixelHeight <= 0) return null
        val cm = if (b.cmPerPx > 0.0) b.cmPerPx else Backdrop.GUESS_CM_PER_PX
        return BoxCm(0.0, 0.0, b.pixelWidth * cm, b.pixelHeight * cm)
    }

    /**
     * The box that holds every shape in the project, and the photo under them when
     * there is one. Empty projects get a 1 m box.
     */
    fun bounds(rooms: List<Room>, extra: BoxCm? = null): BoxCm {
        if (rooms.isEmpty() && extra == null) return BoxCm(0.0, 0.0, 100.0, 100.0)
        if (rooms.isEmpty() && extra != null) return extra
        var minX = Double.MAX_VALUE
        var minY = Double.MAX_VALUE
        var maxX = -Double.MAX_VALUE
        var maxY = -Double.MAX_VALUE
        for (r in rooms) {
            val b = box(r)
            if (b.minX < minX) minX = b.minX
            if (b.minY < minY) minY = b.minY
            if (b.maxX > maxX) maxX = b.maxX
            if (b.maxY > maxY) maxY = b.maxY
        }
        if (extra != null) {
            if (extra.minX < minX) minX = extra.minX
            if (extra.minY < minY) minY = extra.minY
            if (extra.maxX > maxX) maxX = extra.maxX
            if (extra.maxY > maxY) maxY = extra.maxY
        }
        return BoxCm(minX, minY, maxX, maxY)
    }

    /** True when the point is inside the shape. */
    fun contains(room: Room, xCm: Double, yCm: Double): Boolean {
        val poly = footprint(room)
        var inside = false
        var i = 0
        var j = poly.size - 1
        while (i < poly.size) {
            val a = poly[i]
            val b = poly[j]
            if ((a.yCm > yCm) != (b.yCm > yCm)) {
                val xi = a.xCm + (yCm - a.yCm) / (b.yCm - a.yCm) * (b.xCm - a.xCm)
                if (xCm < xi) inside = !inside
            }
            j = i
            i++
        }
        return inside
    }

    /** The shape under the finger, topmost first, or -1. */
    fun hitTest(rooms: List<Room>, xCm: Double, yCm: Double): Int {
        for (i in rooms.indices.reversed()) {
            if (contains(rooms[i], xCm, yCm)) return i
        }
        return -1
    }

    /** True when every corner of [inner] lies inside [outer]: a drawing inside a drawing. */
    fun inside(inner: Room, outer: Room): Boolean {
        if (inner.id == outer.id) return false
        val poly = footprint(inner)
        if (poly.isEmpty()) return false
        return poly.all { contains(outer, it.xCm, it.yCm) }
    }

    /**
     * The shape under the finger, deepest first: a cove drawn inside a ceiling
     * wins over the ceiling it sits in, so it can be picked and edited on its own.
     */
    fun hitTestDeep(rooms: List<Room>, xCm: Double, yCm: Double): Int {
        var best = -1
        var bestArea = Double.MAX_VALUE
        for (i in rooms.indices) {
            if (!contains(rooms[i], xCm, yCm)) continue
            val b = box(rooms[i])
            val area = b.wCm * b.hCm
            if (area <= bestArea) {
                bestArea = area
                best = i
            }
        }
        return best
    }

    /** The smallest shape that holds [index], or -1. Never one of its own children. */
    fun containerFor(rooms: List<Room>, index: Int): Int {
        val room = rooms.getOrNull(index) ?: return -1
        var best = -1
        var bestArea = Double.MAX_VALUE
        for (i in rooms.indices) {
            if (i == index) continue
            if (!inside(room, rooms[i])) continue
            if (!Calc.canBeParent(rooms, room.id, rooms[i].id)) continue
            val b = box(rooms[i])
            val area = b.wCm * b.hCm
            if (area < bestArea) {
                bestArea = area
                best = i
            }
        }
        return best
    }

    /** A free spot for a new shape: to the right of everything, with a gap. */
    fun placeNew(rooms: List<Room>, wCm: Double, hCm: Double): Pt {
        if (rooms.isEmpty()) return Pt(0.0, 0.0)
        val b = bounds(rooms)
        return Pt(b.maxX + 60.0, b.minY)
    }

    /**
     * Lays the shapes out in one row when they all still sit on top of each other,
     * which is what a project saved before the editor looks like.
     */
    fun arrange(rooms: List<Room>): List<Room> {
        if (rooms.size < 2) return rooms
        val stacked = rooms.drop(1).all { it.xCm == 0 && it.yCm == 0 }
        if (!stacked) return rooms
        var x = 0.0
        var y = 0.0
        var rowH = 0.0
        return rooms.map { r ->
            val (w, h) = localSize(r)
            if (x > 0.0 && x + w > 1200.0) {
                x = 0.0
                y += rowH + 60.0
                rowH = 0.0
            }
            val moved = r.copy(xCm = Math.round(x).toInt(), yCm = Math.round(y).toInt())
            x += w + 60.0
            if (h > rowH) rowH = h
            moved
        }
    }

    /**
     * Moves one shape on the plan, snapping to whole centimetres. The columns
     * drawn inside it travel with it: an obstacle that stayed behind would take
     * its area off the wrong ceiling.
     */
    fun moved(room: Room, dxCm: Double, dyCm: Double): Room {
        val dxi = Math.round(dxCm).toInt()
        val dyi = Math.round(dyCm).toInt()
        return room.copy(
            xCm = room.xCm + dxi,
            yCm = room.yCm + dyi,
            obstacles = if (room.obstacles.isEmpty()) room.obstacles else room.obstacles.map {
                it.copy(xCm = it.xCm + dxi, yCm = it.yCm + dyi)
            }
        )
    }

    /**
     * Ear clipping: any simple polygon, convex or not, becomes triangles.
     * The 3D view draws ceilings and walls from this, so a shape he drew by
     * finger keeps its real outline instead of falling back to a box.
     */
    /**
     * True when the outline does not cross itself. A drawn path can cross, and a
     * crossed path has no honest surface: any fill would invent triangles that
     * were never drawn, which is what turns a wall into a spiked wedge in 3D.
     */
    fun isSimple(poly: List<Pt>): Boolean {
        val n = poly.size
        if (n < 4) return n >= 3
        for (i in 0 until n) {
            val a = poly[i]
            val b = poly[(i + 1) % n]
            for (j in i + 2 until n) {
                if (i == 0 && j == n - 1) continue
                val c = poly[j]
                val d = poly[(j + 1) % n]
                if (segmentsCross(a, b, c, d)) return false
            }
        }
        return true
    }

    private fun orient(a: Pt, b: Pt, c: Pt): Double =
        (b.xCm - a.xCm) * (c.yCm - a.yCm) - (b.yCm - a.yCm) * (c.xCm - a.xCm)

    private fun segmentsCross(a: Pt, b: Pt, c: Pt, d: Pt): Boolean {
        val o1 = orient(a, b, c)
        val o2 = orient(a, b, d)
        val o3 = orient(c, d, a)
        val o4 = orient(c, d, b)
        return (o1 > 0 && o2 < 0 || o1 < 0 && o2 > 0) && (o3 > 0 && o4 < 0 || o3 < 0 && o4 > 0)
    }

    fun triangulate(poly: List<Pt>): List<Array<Pt>> {
        val n = poly.size
        if (n < 3) return emptyList()
        val idx = (0 until n).toMutableList()
        var area2 = 0.0
        for (i in 0 until n) {
            val a = poly[i]
            val c = poly[(i + 1) % n]
            area2 += a.xCm * c.yCm - c.xCm * a.yCm
        }
        if (area2 < 0) idx.reverse()

        val out = ArrayList<Array<Pt>>(n - 2)
        var guard = 0
        while (idx.size > 3 && guard < 4000) {
            guard++
            var cut = false
            for (k in idx.indices) {
                val i0 = idx[(k - 1 + idx.size) % idx.size]
                val i1 = idx[k]
                val i2 = idx[(k + 1) % idx.size]
                val a = poly[i0]
                val b = poly[i1]
                val c = poly[i2]
                val cross = (b.xCm - a.xCm) * (c.yCm - a.yCm) - (b.yCm - a.yCm) * (c.xCm - a.xCm)
                if (cross <= 0.0) continue
                var contains = false
                for (j in idx) {
                    if (j == i0 || j == i1 || j == i2) continue
                    if (inTriangle(poly[j], a, b, c)) {
                        contains = true
                        break
                    }
                }
                if (contains) continue
                out.add(arrayOf(a, b, c))
                idx.removeAt(k)
                cut = true
                break
            }
            if (!cut) break
        }
        if (idx.size == 3) out.add(arrayOf(poly[idx[0]], poly[idx[1]], poly[idx[2]]))
        if (out.isEmpty()) {
            for (i in 1 until n - 1) out.add(arrayOf(poly[0], poly[i], poly[i + 1]))
        }
        return out
    }

    private fun inTriangle(p: Pt, a: Pt, b: Pt, c: Pt): Boolean {
        fun side(p1: Pt, p2: Pt, p3: Pt) =
            (p1.xCm - p3.xCm) * (p2.yCm - p3.yCm) - (p2.xCm - p3.xCm) * (p1.yCm - p3.yCm)
        val d1 = side(p, a, b)
        val d2 = side(p, b, c)
        val d3 = side(p, c, a)
        val neg = d1 < 0 || d2 < 0 || d3 < 0
        val pos = d1 > 0 || d2 > 0 || d3 > 0
        return !(neg && pos)
    }

    /** A copy of a shape, set down beside the original with a new id. */
    fun duplicated(rooms: List<Room>, index: Int): Room? {
        val src = rooms.getOrNull(index) ?: return null
        val b = box(src)
        return src.copy(
            id = src.id + "-c" + (rooms.size + 1),
            name = src.name + " (نسخة)",
            xCm = Math.round(b.maxX + 40.0).toInt(),
            yCm = Math.round(b.minY).toInt()
        )
    }
}
