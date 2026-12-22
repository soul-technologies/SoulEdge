package com.soultechnologies.souledge.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The precise half of the editor: the numbers of one side and one corner, and what
 * happens to the rest of the shape when he types them.
 *
 * Both operations keep the outline closed. A side grows from its own middle, so the
 * two sides next to it stretch to follow; a corner turns everything after it around
 * itself, so every length stays exactly what it was. Nothing here can open a gap.
 */
object Geometry {

    fun sideLength(outline: List<Pt>, side: Int): Double {
        if (outline.size < 2) return 0.0
        val i = ((side % outline.size) + outline.size) % outline.size
        val a = outline[i]
        val b = outline[(i + 1) % outline.size]
        return Math.hypot(b.xCm - a.xCm, b.yCm - a.yCm)
    }

    /**
     * The same outline with one side set to [lengthCm], grown or shrunk around that
     * side's own middle. The shape stays closed; the two sides that meet it take the
     * difference, and he sees their new lengths straight away.
     */
    fun withSideLength(outline: List<Pt>, side: Int, lengthCm: Double): List<Pt> {
        if (outline.size < 3 || lengthCm <= 0.0) return outline
        val n = outline.size
        val i = ((side % n) + n) % n
        val j = (i + 1) % n
        val a = outline[i]
        val b = outline[j]
        val dx = b.xCm - a.xCm
        val dy = b.yCm - a.yCm
        val len = Math.hypot(dx, dy)
        if (len < 1e-9) return outline
        val ux = dx / len
        val uy = dy / len
        val mx = (a.xCm + b.xCm) / 2.0
        val my = (a.yCm + b.yCm) / 2.0
        val half = lengthCm / 2.0
        val out = outline.toMutableList()
        out[i] = Pt(mx - ux * half, my - uy * half)
        out[j] = Pt(mx + ux * half, my + uy * half)
        return out
    }

    /** The inside angle at a corner, in degrees. */
    fun angleAt(outline: List<Pt>, corner: Int): Double {
        val n = outline.size
        if (n < 3) return 0.0
        val i = ((corner % n) + n) % n
        val prev = outline[(i - 1 + n) % n]
        val here = outline[i]
        val next = outline[(i + 1) % n]
        val a1 = atan2(prev.yCm - here.yCm, prev.xCm - here.xCm)
        val a2 = atan2(next.yCm - here.yCm, next.xCm - here.xCm)
        var deg = Math.toDegrees(abs(a2 - a1))
        if (deg > 180.0) deg = 360.0 - deg
        return deg
    }

    /**
     * The same outline with one corner set to [degrees], by turning everything after
     * that corner around it. Every side keeps its exact length, so the shape closes
     * the way it did before and only the angles change.
     */
    fun withAngleAt(outline: List<Pt>, corner: Int, degrees: Double): List<Pt> {
        val n = outline.size
        if (n < 3) return outline
        val i = ((corner % n) + n) % n
        val target = degrees.coerceIn(1.0, 179.0)
        val current = angleAt(outline, i)
        if (current <= 0.0) return outline
        // Which way the tail turns: the sign of the turn at this corner.
        val prev = outline[(i - 1 + n) % n]
        val here = outline[i]
        val next = outline[(i + 1) % n]
        // Turn the tail one way, then the other, and keep whichever lands on the
        // angle he typed. The shape itself decides the direction, not a sign rule.
        fun turned(step: Double): List<Pt> {
            val c = cos(step)
            val s = sin(step)
            val out = outline.toMutableList()
            // Everything after the corner turns; the corner itself and everything
            // before it stay exactly where they are, so only the side that closes
            // the shape takes up the turn.
            for (k in 1 until n - i) {
                val idx = i + k
                val dx = outline[idx].xCm - here.xCm
                val dy = outline[idx].yCm - here.yCm
                out[idx] = Pt(here.xCm + dx * c - dy * s, here.yCm + dx * s + dy * c)
            }
            return out
        }
        val step = Math.toRadians(target - current)
        val one = turned(step)
        val two = turned(-step)
        val e1 = Math.abs(angleAt(one, i) - target)
        val e2 = Math.abs(angleAt(two, i) - target)
        return if (e1 <= e2) one else two
    }

    /**
     * A side bowed into a curve: the side's two ends stay exactly where they are and
     * a new middle is pushed out by [bulgeCm] at right angles to it. Pull it back to
     * zero and the side is straight again, because the point sits on the line.
     */
    fun withSideBent(outline: List<Pt>, side: Int, bulgeCm: Double): List<Pt> {
        val n = outline.size
        if (n < 3) return outline
        val i = ((side % n) + n) % n
        // The span is corner to corner: if the side is already bent, the far end is
        // the corner after the bend, and the bend is the point in the middle.
        val bent = bentIndex(outline, i)
        val far = if (bent >= 0) (i + 2) % n else (i + 1) % n
        val a = outline[i]
        val c = outline[far]
        val dx = c.xCm - a.xCm
        val dy = c.yCm - a.yCm
        val len = Math.hypot(dx, dy)
        if (len < 1e-9) return outline
        val mid = Pt((a.xCm + c.xCm) / 2.0, (a.yCm + c.yCm) / 2.0)
        val nx = -dy / len
        val ny = dx / len
        val target = Pt(mid.xCm + nx * bulgeCm, mid.yCm + ny * bulgeCm)
        val out = outline.toMutableList()
        if (bent >= 0) out[bent] = target else out.add(i + 1, target)
        return out
    }

    /**
     * Where the bend point of a side sits in the outline, or -1 when the side is
     * straight. A side is bent when the point after its start is not on the line
     * between its ends.
     */
    fun bentIndex(outline: List<Pt>, side: Int): Int {
        val n = outline.size
        if (n < 4) return -1
        val i = ((side % n) + n) % n
        val a = outline[i]
        val b = outline[(i + 1) % n]
        val c = outline[(i + 2) % n]
        // A bend sits near the middle of the side's own ends. A corner does not: it
        // is at one end, so it can never be mistaken for a bend.
        val acx = c.xCm - a.xCm
        val acy = c.yCm - a.yCm
        val l2 = acx * acx + acy * acy
        if (l2 <= 0.0) return -1
        val t = ((b.xCm - a.xCm) * acx + (b.yCm - a.yCm) * acy) / l2
        if (t <= 0.3 || t >= 0.7) return -1
        // A bend sits in the middle of its span with its two halves the same length.
        // A corner does not: its two sides are whatever the shape is. That is what
        // tells them apart, however far the bend is pulled.
        val l1 = Math.hypot(b.xCm - a.xCm, b.yCm - a.yCm)
        val l2b = Math.hypot(c.xCm - b.xCm, c.yCm - b.yCm)
        val longest = maxOf(l1, l2b)
        if (longest <= 0.0) return -1
        return if (Math.abs(l1 - l2b) / longest < 0.05) i + 1 else -1
    }

    /** How far a side is bowed out from its own ends, in cm. Zero when it is straight. */
    fun bulgeOf(outline: List<Pt>, side: Int): Double {
        val n = outline.size
        if (n < 4) return 0.0
        val i = ((side % n) + n) % n
        val a = outline[i]
        val b = outline[(i + 1) % n]
        val c = outline[(i + 2) % n]
        val dx = b.xCm - a.xCm
        val dy = b.yCm - a.yCm
        val len = Math.hypot(dx, dy)
        if (len < 1e-9) return 0.0
        // The distance from the middle of the chord to the bend point.
        val mx = (a.xCm + c.xCm) / 2.0
        val my = (a.yCm + c.yCm) / 2.0
        return Math.hypot(b.xCm - mx, b.yCm - my)
    }

    /** The straight distance between an arc's two ends, from its radius and sweep. */
    fun arcSpanCm(radiusCm: Double, sweepDeg: Double): Double {
        val half = Math.toRadians(sweepDeg.coerceIn(1.0, 359.0) / 2.0)
        return 2.0 * radiusCm * sin(half)
    }

    /** The radius that gives this span with this sweep - how a typed chord is applied. */
    fun radiusForSpan(spanCm: Double, sweepDeg: Double): Double {
        val half = Math.toRadians(sweepDeg.coerceIn(1.0, 359.0) / 2.0)
        val s = sin(half)
        if (s <= 1e-6) return 0.0
        return spanCm / (2.0 * s)
    }

    /** The bulge of an arc: how far its middle stands out from the chord. */
    fun arcBulgeCm(radiusCm: Double, sweepDeg: Double): Double {
        val half = Math.toRadians(sweepDeg.coerceIn(1.0, 359.0) / 2.0)
        return radiusCm * (1.0 - cos(half))
    }
}
