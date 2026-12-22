package com.soultechnologies.souledge.core

/**
 * What his finger is really pointing at.
 *
 * Every editor that feels good does this: the corner he is about to place is pulled
 * to the nearest thing worth being attached to, and the screen tells him what it
 * caught. The tolerance is handed in from the screen, in centimetres, because a
 * finger's accuracy is measured in pixels, not in metres - the caller converts.
 */
object Snap {

    enum class Kind { CORNER, MIDPOINT, EDGE, GRID, FREE }

    /** A snapped point, and what it snapped to. */
    data class Hit(val at: Pt, val kind: Kind, val sourceId: String? = null)

    /**
     * The nearest thing to [x], [y] within [toleranceCm]: a corner first, then the
     * middle of an edge, then the edge itself, then the grid. Nothing within reach
     * means the point he actually touched.
     */
    fun nearest(
        rooms: List<Room>,
        x: Double,
        y: Double,
        toleranceCm: Double,
        gridCm: Double = 0.0,
        excludeId: String? = null
    ): Hit {
        var best: Hit? = null
        var bestD = toleranceCm

        fun consider(at: Pt, kind: Kind, id: String?) {
            val d = Math.hypot(at.xCm - x, at.yCm - y)
            if (d <= bestD) {
                bestD = d
                best = Hit(at, kind, id)
            }
        }

        val outlines = rooms.filter { it.id != excludeId }.map { it to Layout.footprint(it) }

        // A corner beats everything: it is the thing he is trying to land on.
        outlines.forEach { (room, poly) ->
            poly.forEach { consider(it, Kind.CORNER, room.id) }
        }
        if (best != null) return best!!

        outlines.forEach { (room, poly) ->
            for (i in poly.indices) {
                val a = poly[i]
                val b = poly[(i + 1) % poly.size]
                consider(Pt((a.xCm + b.xCm) / 2.0, (a.yCm + b.yCm) / 2.0), Kind.MIDPOINT, room.id)
            }
        }
        if (best != null) return best!!

        outlines.forEach { (room, poly) ->
            for (i in poly.indices) {
                val a = poly[i]
                val b = poly[(i + 1) % poly.size]
                val dx = b.xCm - a.xCm
                val dy = b.yCm - a.yCm
                val l2 = dx * dx + dy * dy
                if (l2 <= 0.0) continue
                val t = (((x - a.xCm) * dx + (y - a.yCm) * dy) / l2).coerceIn(0.0, 1.0)
                consider(Pt(a.xCm + dx * t, a.yCm + dy * t), Kind.EDGE, room.id)
            }
        }
        if (best != null) return best!!

        if (gridCm > 0.0) {
            val gx = Math.round(x / gridCm) * gridCm
            val gy = Math.round(y / gridCm) * gridCm
            if (Math.hypot(gx - x, gy - y) <= toleranceCm) return Hit(Pt(gx, gy), Kind.GRID)
        }
        return Hit(Pt(x, y), Kind.FREE)
    }

    /**
     * The point pulled onto the nearest 45 degree line from [from], when he is close
     * to one. That is how a hand-drawn wall comes out square without him aiming.
     */
    /**
     * True when the 45° rule actually caught this point: the corner he is about to
     * place would have sat off the diagonal and was pulled onto it. The screen shows
     * a marker so he can see the constraint working instead of guessing why the line
     * jumped.
     */
    fun lockedTo45(from: Pt, to: Pt, toleranceDeg: Double = 7.0): Boolean {
        val snapped = constrain45(from, to, toleranceDeg)
        return Math.hypot(snapped.xCm - to.xCm, snapped.yCm - to.yCm) > 0.05
    }

    fun constrain45(from: Pt, to: Pt, toleranceDeg: Double = 7.0): Pt {
        val dx = to.xCm - from.xCm
        val dy = to.yCm - from.yCm
        val len = Math.hypot(dx, dy)
        if (len < 1e-6) return to
        val angle = Math.toDegrees(Math.atan2(dy, dx))
        val step = Math.round(angle / 45.0) * 45.0
        if (Math.abs(angle - step) > toleranceDeg) return to
        val r = Math.toRadians(step)
        return Pt(from.xCm + Math.cos(r) * len, from.yCm + Math.sin(r) * len)
    }
}
