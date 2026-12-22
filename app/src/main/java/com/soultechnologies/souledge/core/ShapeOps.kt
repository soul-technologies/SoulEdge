package com.soultechnologies.souledge.core

import com.soultechnologies.souledge.core.bool.PolygonBoolean

/**
 * The drawing helpers, as arithmetic on his own outline.
 *
 * Nothing here is a preset and nothing rounds to a box: every result is read off the
 * points he drew, so the area and the quantities that follow are his numbers.
 */
object ShapeOps {

    /** Which way a mirror line runs. */
    enum class Axis { VERTICAL, HORIZONTAL }

    /** The box a list of points occupies. */
    fun box(pts: List<Pt>): BoxCm {
        if (pts.isEmpty()) return BoxCm(0.0, 0.0, 100.0, 100.0)
        return BoxCm(
            pts.minOf { it.xCm },
            pts.minOf { it.yCm },
            pts.maxOf { it.xCm },
            pts.maxOf { it.yCm }
        )
    }

    /**
     * The other half of a shape he drew half of. The mirror line runs through the
     * middle of what he drew, so the result sits next to it and the two halves meet.
     */
    fun mirror(outline: List<Pt>, axis: Axis, atCm: Double = Double.NaN): List<Pt> {
        if (outline.isEmpty()) return outline
        val b = box(outline)
        // The line is his to place: the edge he is mirroring about, in centimetres.
        // With no line given, the middle of what he drew is the line.
        val line = if (atCm.isNaN()) {
            when (axis) {
                Axis.VERTICAL -> (b.minX + b.maxX) / 2.0
                Axis.HORIZONTAL -> (b.minY + b.maxY) / 2.0
            }
        } else atCm
        return outline.map { p ->
            when (axis) {
                Axis.VERTICAL -> Pt(2.0 * line - p.xCm, p.yCm)
                Axis.HORIZONTAL -> Pt(p.xCm, 2.0 * line - p.yCm)
            }
        }
    }

    /**
     * [count] copies placed evenly between two points, with an inset from each end.
     * One copy lands in the middle; more than one spreads them with equal gaps, so a
     * row of spots along a wall is even by arithmetic, not by eye.
     */
    fun evenlyAlong(a: Pt, b: Pt, count: Int, insetCm: Double = 0.0): List<Pt> {
        if (count <= 0) return emptyList()
        val dx = b.xCm - a.xCm
        val dy = b.yCm - a.yCm
        val len = Math.hypot(dx, dy)
        if (len < 1e-9) return List(count) { a }
        val ux = dx / len
        val uy = dy / len
        val inset = insetCm.coerceIn(0.0, len / 2.0)
        val from = Pt(a.xCm + ux * inset, a.yCm + uy * inset)
        val to = Pt(b.xCm - ux * inset, b.yCm - uy * inset)
        if (count == 1) return listOf(Pt((from.xCm + to.xCm) / 2.0, (from.yCm + to.yCm) / 2.0))
        val span = Math.hypot(to.xCm - from.xCm, to.yCm - from.yCm)
        return (0 until count).map { i ->
            val t = i.toDouble() / (count - 1).toDouble()
            Pt(from.xCm + ux * span * t, from.yCm + uy * span * t)
        }
    }

    /** The shortest distance between two outlines, in centimetres. Zero when they touch. */
    fun distance(a: List<Pt>, b: List<Pt>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (a.size == 1 && b.size == 1) {
            return Math.hypot(b[0].xCm - a[0].xCm, b[0].yCm - a[0].yCm)
        }
        var best = Double.MAX_VALUE
        for (i in a.indices) {
            val a1 = a[i]
            val a2 = a[(i + 1) % a.size]
            for (j in b.indices) {
                val b1 = b[j]
                val b2 = b[(j + 1) % b.size]
                val d = segmentDistance(a1, a2, b1, b2)
                if (d < best) best = d
            }
        }
        return if (best == Double.MAX_VALUE) 0.0 else best
    }

    /**
     * The same outline with every corner rounded to [radiusCm]. A corner is cut back
     * along both of its sides and bridged with a short arc, so the shape keeps his
     * sizes and loses only the sharp point. The radius is clamped to half of the
     * shorter side at that corner: a corner cannot eat the side it stands on.
     */
    fun rounded(outline: List<Pt>, radiusCm: Double, steps: Int = 8): List<Pt> {
        if (outline.size < 3 || radiusCm <= 0.0) return outline
        val out = ArrayList<Pt>(outline.size * (steps + 1))
        val n = outline.size
        for (i in 0 until n) {
            val prev = outline[(i - 1 + n) % n]
            val here = outline[i]
            val next = outline[(i + 1) % n]
            val toPrev = Math.hypot(here.xCm - prev.xCm, here.yCm - prev.yCm)
            val toNext = Math.hypot(next.xCm - here.xCm, next.yCm - here.yCm)
            val r = minOf(radiusCm, toPrev / 2.0, toNext / 2.0)
            if (r <= 1e-9) {
                out.add(here)
                continue
            }
            val ux1 = (prev.xCm - here.xCm) / toPrev
            val uy1 = (prev.yCm - here.yCm) / toPrev
            val ux2 = (next.xCm - here.xCm) / toNext
            val uy2 = (next.yCm - here.yCm) / toNext
            val p1 = Pt(here.xCm + ux1 * r, here.yCm + uy1 * r)
            val p2 = Pt(here.xCm + ux2 * r, here.yCm + uy2 * r)
            // A quadratic through the two cut points, pulled towards the corner, reads
            // as a round corner at drawing size without inventing a bigger shape.
            for (s in 0..steps) {
                val t = s.toDouble() / steps.toDouble()
                val mt = 1.0 - t
                val x = mt * mt * p1.xCm + 2 * mt * t * here.xCm + t * t * p2.xCm
                val y = mt * mt * p1.yCm + 2 * mt * t * here.yCm + t * t * p2.yCm
                out.add(Pt(x, y))
            }
        }
        return out
    }

    /**
     * Cuts a shape in two along the line through [p1] and [p2]. The two pieces come
     * back as outlines, and their areas add up to the original because both are cut
     * from it by the same boolean, not drawn by hand.
     */
    fun split(outline: List<Pt>, p1: Pt, p2: Pt): List<List<Pt>> {
        if (outline.size < 3) return listOf(outline)
        val dx = p2.xCm - p1.xCm
        val dy = p2.yCm - p1.yCm
        if (Math.hypot(dx, dy) < 1e-9) return listOf(outline)
        val left = clipHalfPlane(outline, p1, p2, keepLeft = true)
        val right = clipHalfPlane(outline, p1, p2, keepLeft = false)
        val pieces = listOf(left, right).filter { it.size >= 3 && area(it) > 1e-6 }
        // Nothing was cut, or the line missed the shape: he keeps his shape whole
        // rather than getting a piece with a missing area in his price.
        return if (pieces.size < 2) listOf(outline) else pieces
    }

    /**
     * The part of a polygon on one side of the line through [p1] and [p2], by
     * clipping each edge against that line. Every square centimetre ends up on
     * exactly one side, which is why the two pieces add back to the whole.
     */
    fun clipHalfPlane(poly: List<Pt>, p1: Pt, p2: Pt, keepLeft: Boolean): List<Pt> {
        if (poly.size < 3) return emptyList()
        val dx = p2.xCm - p1.xCm
        val dy = p2.yCm - p1.yCm
        fun side(p: Pt): Double {
            val v = dx * (p.yCm - p1.yCm) - dy * (p.xCm - p1.xCm)
            return if (keepLeft) v else -v
        }
        val out = ArrayList<Pt>(poly.size + 2)
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            val sa = side(a)
            val sb = side(b)
            if (sa >= 0) out.add(a)
            if ((sa > 0 && sb < 0) || (sa < 0 && sb > 0)) {
                val t = sa / (sa - sb)
                out.add(Pt(a.xCm + (b.xCm - a.xCm) * t, a.yCm + (b.yCm - a.yCm) * t))
            }
        }
        return out
    }

    /** What came out of a union or a subtraction. */
    data class Combined(
        /** The areas that came out. More than one means the shape was cut apart. */
        val rings: List<List<Pt>>,
        /** The net area, in square centimetres, with holes taken off. */
        val areaCm2: Double,
        /** True when the geometry refused to close the boundary. He gets no shape. */
        val refused: Boolean
    )

    /**
     * Joins two outlines, or takes the second out of the first.
     *
     * The area comes from the result rings with the holes subtracted, so a shape with
     * a hole in it cannot be billed as if the hole were board. When the boundary
     * cannot be closed the result is [Combined.refused] and empty: he is told to nudge
     * the shape, because a wrong area would go straight into his price.
     */
    fun combine(a: List<Pt>, b: List<Pt>, subtract: Boolean): Combined {
        if (a.size < 3 || b.size < 3) return Combined(emptyList(), 0.0, false)
        return try {
            val res = if (subtract) {
                PolygonBoolean.difference(toBool(a), toBool(b))
            } else {
                PolygonBoolean.union(toBool(a), toBool(b))
            }
            val rings = res.polygons.map { poly -> poly.outer.map { Pt(it.x, it.y) } }
                .filter { it.size >= 3 }
            Combined(rings, res.area, false)
        } catch (e: com.soultechnologies.souledge.core.bool.GeometryOverlayException) {
            Combined(emptyList(), 0.0, true)
        }
    }

    /** The area of an outline, by the shoelace rule, in square centimetres. */
    fun area(outline: List<Pt>): Double {
        if (outline.size < 3) return 0.0
        var s = 0.0
        for (i in outline.indices) {
            val a = outline[i]
            val b = outline[(i + 1) % outline.size]
            s += a.xCm * b.yCm - b.xCm * a.yCm
        }
        return Math.abs(s) / 2.0
    }

    private fun toBool(pts: List<Pt>): com.soultechnologies.souledge.core.bool.Polygon =
        com.soultechnologies.souledge.core.bool.Polygon(pts.map { com.soultechnologies.souledge.core.bool.Pt(it.xCm, it.yCm) })

    private fun cross(ax: Double, ay: Double, bx: Double, by: Double) = ax * by - ay * bx

    private fun pointSegment(px: Double, py: Double, ax: Double, ay: Double, bx: Double, by: Double): Double {
        val vx = bx - ax
        val vy = by - ay
        val wx = px - ax
        val wy = py - ay
        val vv = vx * vx + vy * vy
        val t = if (vv <= 1e-12) 0.0 else ((wx * vx + wy * vy) / vv).coerceIn(0.0, 1.0)
        return Math.hypot(px - (ax + vx * t), py - (ay + vy * t))
    }

    private fun segmentDistance(a1: Pt, a2: Pt, b1: Pt, b2: Pt): Double {
        val d1 = cross(a2.xCm - a1.xCm, a2.yCm - a1.yCm, b1.xCm - a1.xCm, b1.yCm - a1.yCm)
        val d2 = cross(a2.xCm - a1.xCm, a2.yCm - a1.yCm, b2.xCm - a1.xCm, b2.yCm - a1.yCm)
        val d3 = cross(b2.xCm - b1.xCm, b2.yCm - b1.yCm, a1.xCm - b1.xCm, a1.yCm - b1.yCm)
        val d4 = cross(b2.xCm - b1.xCm, b2.yCm - b1.yCm, a2.xCm - b1.xCm, a2.yCm - b1.yCm)
        if (((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))) {
            return 0.0
        }
        return minOf(
            pointSegment(a1.xCm, a1.yCm, b1.xCm, b1.yCm, b2.xCm, b2.yCm),
            pointSegment(a2.xCm, a2.yCm, b1.xCm, b1.yCm, b2.xCm, b2.yCm),
            pointSegment(b1.xCm, b1.yCm, a1.xCm, a1.yCm, a2.xCm, a2.yCm),
            pointSegment(b2.xCm, b2.yCm, a1.xCm, a1.yCm, a2.xCm, a2.yCm)
        )
    }
}
