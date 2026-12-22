package com.soultechnologies.souledge.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The geometry of the shapes he can draw, from his own numbers.
 *
 * One rule keeps this honest: every kind produces the same thing the finger-drawn
 * shape produces - a list of points - so the plan, the 3D, the nesting, the
 * hit-testing and the cutting plan all keep working with no special case, and the
 * quantities come from [Calc] on top of it.
 */
object Shapes {

    /** Points around a circle: enough that it reads as round, few enough to stay fast. */
    private const val CIRCLE_SIDES = 64

    /**
     * The shape's own outline in its local centimetres, starting at 0,0. This is
     * what the drawing and the 3D use; a rectangle and a finger outline come from
     * the shape's own fields, everything else is generated here.
     */
    fun outline(room: Room): List<Pt> {
        // An outline he edited with his finger is the shape, whatever kind it
        // started as. Everything downstream reads this and nothing regenerates over
        // his work.
        room.outline?.takeIf { it.size >= 3 }?.let { return it }
        return when (room.shape) {
            ShapeKind.RECT -> {
                val w = room.lengthCm.toDouble()
                val h = if (room.type.isCeiling) room.widthCm.toDouble() else WALL_THICKNESS_CM
                listOf(Pt(0.0, 0.0), Pt(w, 0.0), Pt(w, h), Pt(0.0, h))
            }
            ShapeKind.CIRCLE -> {
                val r = room.radiusCm.toDouble().coerceAtLeast(1.0)
                (0 until CIRCLE_SIDES).map { i ->
                    val a = 2.0 * PI * i / CIRCLE_SIDES
                    Pt(r + r * cos(a), r + r * sin(a))
                }
            }
            ShapeKind.TRIANGLE -> {
                // A right triangle on his base and height: the corner he actually draws.
                val b = room.lengthCm.toDouble().coerceAtLeast(1.0)
                val h = room.widthCm.toDouble().coerceAtLeast(1.0)
                listOf(Pt(0.0, 0.0), Pt(b, 0.0), Pt(0.0, h))
            }
            ShapeKind.STEPPED -> stepped(room)
            ShapeKind.ARC -> arc(room)
            ShapeKind.POLY -> listOf(Pt(0.0, 0.0), Pt(room.lengthCm.toDouble(), 0.0))
        }
    }

    /** A staircase: each step runs one width across and goes one step deeper. */
    fun stepped(room: Room): List<Pt> {
        val n = room.stepCount.coerceIn(1, 20)
        val w = room.stepWidthCm.toDouble().coerceAtLeast(1.0)
        val d = room.stepDepthCm.toDouble().coerceAtLeast(1.0)
        val out = ArrayList<Pt>()
        out.add(Pt(0.0, 0.0))
        out.add(Pt(n * w, 0.0))
        for (i in n - 1 downTo 0) {
            out.add(Pt((i + 1) * w, (i + 1) * d))
            out.add(Pt(i * w, (i + 1) * d))
            out.add(Pt(i * w, i * d))
        }
        // Consecutive duplicates would confuse the triangulation.
        val clean = ArrayList<Pt>(out.size)
        out.forEach { p ->
            val last = clean.lastOrNull()
            if (last == null || last.xCm != p.xCm || last.yCm != p.yCm) clean.add(p)
        }
        if (clean.size > 1) {
            val first = clean.first()
            val last = clean.last()
            if (first.xCm == last.xCm && first.yCm == last.yCm) clean.removeAt(clean.size - 1)
        }
        return clean
    }

    /** A band along an arc: his radius, his sweep, his band width. */
    fun arc(room: Room): List<Pt> {
        val r = room.radiusCm.toDouble().coerceAtLeast(1.0)
        val sweep = room.sweepDeg.coerceIn(1, 359).toDouble()
        val w = room.widthCm.toDouble().coerceAtLeast(1.0)
        val steps = 36
        val out = ArrayList<Pt>(steps * 2 + 2)
        val outer = r + w / 2.0
        val inner = (r - w / 2.0).coerceAtLeast(1.0)
        for (i in 0..steps) {
            val a = Math.toRadians(sweep * i / steps)
            out.add(Pt(outer * cos(a), outer * sin(a)))
        }
        for (i in steps downTo 0) {
            val a = Math.toRadians(sweep * i / steps)
            out.add(Pt(inner * cos(a), inner * sin(a)))
        }
        return out
    }

    /** The box the shape needs, in centimetres: width and depth. */
    fun size(room: Room): Pair<Double, Double> {
        val poly = outline(room)
        if (poly.isEmpty()) return 0.0 to 0.0
        val w = poly.maxOf { it.xCm }
        val h = poly.maxOf { it.yCm }
        return w to h
    }

    /** True when this kind takes its numbers from fields rather than from a drawn outline. */
    fun generated(kind: ShapeKind): Boolean = kind != ShapeKind.POLY

    /** The area from his numbers, exact where an exact formula exists. */
    fun areaM2(room: Room): Double {
        return when (room.shape) {
            ShapeKind.CIRCLE -> {
                val r = room.radiusCm / 100.0
                PI * r * r
            }
            ShapeKind.TRIANGLE -> 0.5 * (room.lengthCm / 100.0) * (room.widthCm / 100.0)
            ShapeKind.ARC -> {
                val r = room.radiusCm / 100.0
                val sweep = Math.toRadians(room.sweepDeg.coerceIn(1, 359).toDouble())
                r * sweep * (room.widthCm / 100.0)
            }
            ShapeKind.STEPPED -> {
                // The sum of his steps, not the box around them.
                val n = room.stepCount.coerceIn(1, 20)
                val w = room.stepWidthCm / 100.0
                val d = room.stepDepthCm / 100.0
                (1..n).sumOf { i -> w * (d * i) }
            }
            ShapeKind.RECT, ShapeKind.POLY -> Calc.polyAreaM2(outline(room))
        }
    }

    /** The perimeter from his numbers: the real edge, not the box. */
    fun perimeterM(room: Room): Double {
        return when (room.shape) {
            ShapeKind.CIRCLE -> 2.0 * PI * (room.radiusCm / 100.0)
            ShapeKind.TRIANGLE -> {
                val b = room.lengthCm / 100.0
                val h = room.widthCm / 100.0
                b + h + sqrt(b * b + h * h)
            }
            ShapeKind.ARC -> {
                val r = room.radiusCm / 100.0
                val sweep = Math.toRadians(room.sweepDeg.coerceIn(1, 359).toDouble())
                2.0 * r * sweep + 2.0 * (room.widthCm / 100.0)
            }
            ShapeKind.STEPPED, ShapeKind.RECT, ShapeKind.POLY -> Calc.polyPerimeterM(outline(room))
        }
    }
}
