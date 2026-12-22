package com.soultechnologies.souledge.core.bool

/*
 * PolygonBoolean.kt
 *
 * Union / difference / intersection of simple polygons, for SoulEdge.
 *
 * Self-contained: no Android imports, no dependencies outside the Kotlin standard
 * library. Only kotlin.math is used.
 *
 * INTEGRATION: add your own package line as the very first line of this file, e.g.
 *
 *     package com.soultechnologies.souledge.geometry
 *
 * and give the test file the same package line. Nothing else needs changing.
 *
 * WHAT IT DOES
 *   Boolean operations over polygons whose edges are straight segments. The app's
 *   curves (circles, arcs, bent sides) are already polylines by the time they get
 *   here, so a curve is just a polygon with many vertices.
 *
 * HOW IT WORKS
 *   Overlay by planar arrangement:
 *     1. snap every vertex onto a grid of size tau,
 *     2. split every edge at every crossing with the other shape (snap rounding),
 *     3. for each remaining atomic edge, decide whether the result is on its left
 *        side, its right side, both or neither, by asking the ORIGINAL polygons for
 *        the winding number at two probe points either side of the edge,
 *     4. keep the edges where the answer changes, oriented so the result is on the
 *        left, and walk them into closed rings,
 *     5. rings with positive signed area are outlines, negative are holes; each hole
 *        is attached to the smallest outline that contains it.
 *
 *   This is the same family as Weiler-Atherton and the overlay used by GEOS and
 *   CGAL. No new algorithm, and nothing about it depends on input vertex order.
 *
 * TOLERANCE
 *   tau = 1e-9 x (largest coordinate magnitude in the inputs, at least 1).
 *   For a 1000 cm room that is 1e-6 cm, i.e. 10 nanometres. Reasoning in the note.
 */

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/** A point in the drawing plane, in centimetres (or whatever unit the caller uses). */
data class Pt(val x: Double, val y: Double) {
    operator fun plus(o: Pt): Pt = Pt(x + o.x, y + o.y)
    operator fun minus(o: Pt): Pt = Pt(x - o.x, y - o.y)
    operator fun times(k: Double): Pt = Pt(x * k, y * k)

    /** z of the 3D cross product. Positive when [o] is counter-clockwise from this. */
    fun cross(o: Pt): Double = x * o.y - y * o.x
    fun dot(o: Pt): Double = x * o.x + y * o.y
    fun len(): Double = hypot(x, y)
    val isFinite: Boolean get() = x.isFinite() && y.isFinite()

    fun distanceTo(o: Pt): Double = hypot(x - o.x, y - o.y)
}

/**
 * One closed area: an outer ring plus zero or more hole rings.
 * A ring is a list of points with NO repeated closing point: the last point joins
 * back to the first implicitly.
 */
class Polygon(val outer: List<Pt>, val holes: List<List<Pt>> = emptyList()) {

    val rings: List<List<Pt>>
        get() = if (holes.isEmpty()) listOf(outer) else ArrayList<List<Pt>>(holes.size + 1).also {
            it.add(outer)
            it.addAll(holes)
        }

    override fun toString(): String = "Polygon(outer=${outer.size} pts, holes=${holes.size})"
}

enum class BoolOp { UNION, INTERSECTION, DIFFERENCE }

/**
 * Thrown when the inputs are so close to degenerate that the overlay cannot close a
 * boundary. It is deliberately not swallowed: a shape that is quietly missing a piece
 * would change the quantities, and the caller must never price work off that.
 * The caller should catch it and ask for the shape to be redrawn or nudged.
 */
class GeometryOverlayException(message: String) : RuntimeException(message)

/** The result of a boolean operation: the areas it produced, with their own measurements. */
class BoolResult(
    val polygons: List<Polygon>,
    /** Net area of [polygons], holes subtracted. */
    val area: Double,
    /** Total length of every ring in [polygons], outlines and holes together. */
    val perimeter: Double
) {
    val isEmpty: Boolean get() = polygons.isEmpty()
    val ringCount: Int get() = polygons.fold(0) { acc, p -> acc + 1 + p.holes.size }

    override fun toString(): String =
        "BoolResult(polygons=${polygons.size}, rings=$ringCount, area=$area, perimeter=$perimeter)"
}

/**
 * Union, difference and intersection of simple polygons.
 *
 * Stateless: no mutable state survives a call, so it is safe to call from any thread.
 */
object PolygonBoolean {

    /** Grid step as a fraction of the drawing's largest coordinate magnitude. */
    const val REL_TOLERANCE: Double = 1e-9

    /** Fraction of the distance to the nearest other edge at which probe points are placed. */
    private const val PROBE_FRACTION = 0.4

    /** Relative size below which a ring is treated as numerically empty. */
    private const val AREA_EPS_REL = 1e-8

    // ---------------------------------------------------------------- public API

    fun union(a: Polygon, b: Polygon): BoolResult = overlay(a, b, BoolOp.UNION)
    fun intersection(a: Polygon, b: Polygon): BoolResult = overlay(a, b, BoolOp.INTERSECTION)
    fun difference(a: Polygon, b: Polygon): BoolResult = overlay(a, b, BoolOp.DIFFERENCE)

    fun union(a: List<Pt>, b: List<Pt>): BoolResult = overlay(Polygon(a), Polygon(b), BoolOp.UNION)
    fun intersection(a: List<Pt>, b: List<Pt>): BoolResult =
        overlay(Polygon(a), Polygon(b), BoolOp.INTERSECTION)

    fun difference(a: List<Pt>, b: List<Pt>): BoolResult =
        overlay(Polygon(a), Polygon(b), BoolOp.DIFFERENCE)

    // Mixed forms, so callers can pass a raw point list on either side.
    fun union(a: List<Pt>, b: Polygon): BoolResult = overlay(Polygon(a), b, BoolOp.UNION)
    fun union(a: Polygon, b: List<Pt>): BoolResult = overlay(a, Polygon(b), BoolOp.UNION)
    fun intersection(a: List<Pt>, b: Polygon): BoolResult =
        overlay(Polygon(a), b, BoolOp.INTERSECTION)

    fun intersection(a: Polygon, b: List<Pt>): BoolResult =
        overlay(a, Polygon(b), BoolOp.INTERSECTION)

    fun difference(a: List<Pt>, b: Polygon): BoolResult = overlay(Polygon(a), b, BoolOp.DIFFERENCE)
    fun difference(a: Polygon, b: List<Pt>): BoolResult = overlay(a, Polygon(b), BoolOp.DIFFERENCE)

    /**
     * Union of any number of shapes. Every shape is combined in one pass, so pieces
     * never double up. Empty input gives an empty result.
     */
    fun unionAll(shapes: List<Polygon>): BoolResult {
        if (shapes.isEmpty()) return BoolResult(emptyList(), 0.0, 0.0)
        var scale = 1.0
        for (s in shapes) scale = max(scale, maxAbs(s.rings))
        val tau = REL_TOLERANCE * scale
        val areaEps = AREA_EPS_REL * scale * scale
        val normalized = shapes.map { normalize(it.rings, tau) }.filter { it.isNotEmpty() }
        if (normalized.isEmpty()) return BoolResult(emptyList(), 0.0, 0.0)
        return runCore(normalized, tau, areaEps) { flags ->
            var any = false
            for (f in flags) if (f) { any = true; break }
            any
        }
    }

    /** Signed area of one ring: positive when counter-clockwise. */
    fun signedArea(ring: List<Pt>): Double {
        if (ring.size < 3) return 0.0
        var s = 0.0
        var j = ring.size - 1
        for (i in ring.indices) {
            s += ring[j].x * ring[i].y - ring[i].x * ring[j].y
            j = i
        }
        return s * 0.5
    }

    /** Length of one ring's outline. */
    fun ringLength(ring: List<Pt>): Double {
        if (ring.size < 2) return 0.0
        var s = 0.0
        for (i in ring.indices) s += ring[i].distanceTo(ring[(i + 1) % ring.size])
        return s
    }

    fun area(p: Polygon): Double = p.rings.sumOf { signedArea(it) }

    fun perimeter(p: Polygon): Double = p.rings.sumOf { ringLength(it) }

    /**
     * Point-in-polygon, holes respected. Points exactly on the boundary are undefined.
     * Works whatever winding order the caller used for the rings.
     */
    fun contains(p: Polygon, pt: Pt): Boolean {
        if (winding(listOf(p.outer), pt) == 0) return false
        for (h in p.holes) if (winding(listOf(h), pt) != 0) return false
        return true
    }

    // ---------------------------------------------------------------- the overlay

    private fun overlay(pa: Polygon, pb: Polygon, op: BoolOp): BoolResult {
        val scale = max(1.0, max(maxAbs(pa.rings), maxAbs(pb.rings)))
        val tau = REL_TOLERANCE * scale
        val areaEps = AREA_EPS_REL * scale * scale
        val a = normalize(pa.rings, tau)
        val b = normalize(pb.rings, tau)
        if (a.isEmpty() || b.isEmpty()) {
            // One side has no area. Union keeps the other, intersection is empty,
            // difference keeps the left side only.
            val survivor = when (op) {
                BoolOp.UNION -> if (a.isEmpty()) b else a
                BoolOp.INTERSECTION -> emptyList()
                BoolOp.DIFFERENCE -> a
            }
            if (survivor.isEmpty()) return BoolResult(emptyList(), 0.0, 0.0)
            return assemble(survivor, tau, areaEps)
        }
        return runCore(listOf(a, b), tau, areaEps) { flags ->
            when (op) {
                BoolOp.UNION -> flags[0] || flags[1]
                BoolOp.INTERSECTION -> flags[0] && flags[1]
                BoolOp.DIFFERENCE -> flags[0] && !flags[1]
            }
        }
    }

    /**
     * The shared engine. [shapes] are already normalized (snapped, cleaned, oriented).
     * [keep] decides, from whether the probe point is inside each shape, whether that
     * point is in the result.
     */
    private fun runCore(
        shapes: List<List<List<Pt>>>,
        tau: Double,
        areaEps: Double,
        keep: (BooleanArray) -> Boolean
    ): BoolResult {
        // Snap rounding, part 1: every input vertex within the cluster radius becomes
        // one shared point, so the two shapes cannot disagree about where they meet.
        val cluster = Cluster(2.0 * tau)
        val merged = shapes.map { shape ->
            shape.map { ring ->
                val out = ArrayList<Pt>(ring.size)
                for (p in ring) {
                    val q = cluster.representative(p)
                    if (out.isEmpty() || out[out.size - 1] != q) out.add(q)
                }
                out
            }
        }

        val allSegs = merged.map { edgesOf(it) }
        for (i in allSegs.indices) {
            for (j in i + 1 until allSegs.size) {
                for (sa in allSegs[i]) for (sb in allSegs[j]) splitAt(sa, sb, tau)
            }
        }

        // Snap rounding, part 2: crossing points go through the same cluster, so a
        // crossing that should land on a vertex does land on it.
        for (segs in allSegs) for (seg in segs) {
            if (seg.splits.isEmpty()) continue
            val mapped = ArrayList<Pt>(seg.splits.size)
            for (p in seg.splits) {
                val q = cluster.representative(p)
                if (q != seg.a && q != seg.b) mapped.add(q)
            }
            seg.splits.clear()
            seg.splits.addAll(mapped)
        }

        // Every distinct piece of every edge, in one canonical direction (u < v).
        var pieces = LinkedHashSet<Pair<Pt, Pt>>()
        for (segs in allSegs) collectPieces(segs, pieces, tau)

        // Snap rounding, part 3: an arrangement is only usable if no vertex sits within
        // the tolerance of an edge it is not an endpoint of. A crossing point that
        // rounded away from a nearby vertex leaves exactly that, so pull such edges onto
        // the vertex until nothing is left dangling.
        pieces = repairTouchingVertices(pieces, 2.0 * tau)

        val edgeList = ArrayList<AtomicEdge>(pieces.size)
        for ((u, v) in pieces) {
            val d = v - u
            val len = d.len()
            if (len < tau) continue
            edgeList.add(AtomicEdge(u, v, d, len))
        }
        if (edgeList.isEmpty()) return BoolResult(emptyList(), 0.0, 0.0)

        // Probe distance per edge: small enough that the probe cannot reach another edge.
        val deltas = DoubleArray(edgeList.size)
        for (i in edgeList.indices) {
            val e = edgeList[i]
            var best = Double.MAX_VALUE
            for (j in edgeList.indices) {
                if (i == j) continue
                val other = edgeList[j]
                val d = pointSegmentDistance(e.mid, other.u, other.v)
                if (d < best) {
                    best = d
                    if (best == 0.0) break
                }
            }
            if (best == Double.MAX_VALUE) best = e.len
            deltas[i] = PROBE_FRACTION * best
            if (deltas[i] < 1e-3 * tau) deltas[i] = 1e-3 * tau
        }

        // Keep the edges where the result changes side, oriented result-on-the-left.
        val flags = BooleanArray(shapes.size)
        val boundary = ArrayList<Pair<Pt, Pt>>()
        for (i in edgeList.indices) {
            val e = edgeList[i]
            val n = Pt(-e.d.y / e.len, e.d.x / e.len)
            val pLeft = e.mid + n * deltas[i]
            val pRight = e.mid - n * deltas[i]
            for (k in shapes.indices) flags[k] = winding(shapes[k], pLeft) != 0
            val inLeft = keep(flags)
            for (k in shapes.indices) flags[k] = winding(shapes[k], pRight) != 0
            val inRight = keep(flags)
            if (inLeft == inRight) continue
            boundary.add(if (inLeft) Pair(e.u, e.v) else Pair(e.v, e.u))
        }
        if (boundary.isEmpty()) return BoolResult(emptyList(), 0.0, 0.0)

        val traced = traceRings(boundary)
        if (traced.second > 0) {
            throw GeometryOverlayException(
                "boundary could not be closed for ${traced.second} of " +
                    "${boundary.size} edges; the two shapes meet within " +
                    "${2.0 * tau} cm of each other without sharing a vertex"
            )
        }
        return assemble(traced.first, tau, areaEps)
    }

    /**
     * Splits any edge that passes within [tau] of a vertex of the arrangement, so the
     * graph has no vertex hovering just off an edge. Repeats until stable, because a new
     * short edge can itself pass near another vertex.
     */
    private fun repairTouchingVertices(
        input: LinkedHashSet<Pair<Pt, Pt>>,
        tau: Double
    ): LinkedHashSet<Pair<Pt, Pt>> {
        var current = input
        for (round in 0 until 4) {
            val vertices = HashSet<Pt>()
            for ((a, b) in current) {
                vertices.add(a)
                vertices.add(b)
            }
            val next = LinkedHashSet<Pair<Pt, Pt>>()
            var changed = false
            for ((a, b) in current) {
                val d = b - a
                val len = d.len()
                if (len <= 0.0) continue
                var hits: ArrayList<Pt>? = null
                for (v in vertices) {
                    if (v == a || v == b) continue
                    if (pointSegmentDistance(v, a, b) <= tau) {
                        if (hits == null) hits = ArrayList(2)
                        hits.add(v)
                    }
                }
                if (hits == null) {
                    next.add(Pair(a, b))
                    continue
                }
                changed = true
                var prev = a
                for (v in hits.sortedBy { (it - a).dot(d) / len }) {
                    if (v != prev) {
                        next.add(canonical(prev, v))
                        prev = v
                    }
                }
                if (prev != b) next.add(canonical(prev, b))
            }
            current = next
            if (!changed) break
        }
        return current
    }

    private class AtomicEdge(val u: Pt, val v: Pt, val d: Pt, val len: Double) {
        val mid: Pt = Pt((u.x + v.x) * 0.5, (u.y + v.y) * 0.5)
    }

    /**
     * Keeps one representative point per cluster of points lying within [radius] of each
     * other. A grid of cells [radius] wide means only the 3x3 neighbouring cells ever
     * need checking, so this stays linear.
     */
    private class Cluster(private val radius: Double) {
        private val buckets = HashMap<Long, MutableList<Pt>>()

        private fun key(cx: Long, cy: Long): Long = cx * 73856093L xor cy * 19349663L

        fun representative(p: Pt): Pt {
            val cx = Math.floor(p.x / radius).toLong()
            val cy = Math.floor(p.y / radius).toLong()
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val list = buckets[key(cx + dx, cy + dy)] ?: continue
                    for (q in list) if (q.distanceTo(p) <= radius) return q
                }
            }
            buckets.getOrPut(key(cx, cy)) { ArrayList() }.add(p)
            return p
        }
    }

    private class Seg(val a: Pt, val b: Pt) {
        val splits = ArrayList<Pt>()
    }

    private fun edgesOf(shape: List<List<Pt>>): List<Seg> {
        val out = ArrayList<Seg>()
        for (ring in shape) {
            val n = ring.size
            for (i in 0 until n) {
                val p = ring[i]
                val q = ring[(i + 1) % n]
                if (p != q) out.add(Seg(p, q))
            }
        }
        return out
    }

    private fun collectPieces(segs: List<Seg>, into: MutableSet<Pair<Pt, Pt>>, tau: Double) {
        for (s in segs) {
            val d = s.b - s.a
            val len = d.len()
            if (len < tau) continue
            val ordered = ArrayList<Pt>()
            ordered.add(s.a)
            if (s.splits.isNotEmpty()) {
                val inner = s.splits.distinct().sortedBy { (it - s.a).dot(d) / len }
                for (p in inner) if (p != s.a && p != s.b) ordered.add(p)
            }
            ordered.add(s.b)
            var prev = ordered[0]
            for (i in 1 until ordered.size) {
                val cur = ordered[i]
                if (cur != prev) {
                    into.add(canonical(prev, cur))
                    prev = cur
                }
            }
        }
    }

    /**
     * Record where two edges meet. The crossing point is computed once and the same
     * snapped point is handed to both edges, so the two sides cannot disagree.
     */
    private fun splitAt(s1: Seg, s2: Seg, tau: Double) {
        val d1 = s1.b - s1.a
        val d2 = s2.b - s2.a
        val l1 = d1.len()
        val l2 = d2.len()
        if (l1 <= 0.0 || l2 <= 0.0) return
        val denom = d1.cross(d2)
        if (abs(denom) > 1e-12 * l1 * l2) {
            val q = s2.a - s1.a
            val t = q.cross(d2) / denom
            val u = q.cross(d1) / denom
            if (t < -1e-12 || t > 1.0 + 1e-12 || u < -1e-12 || u > 1.0 + 1e-12) return
            val ip = snap(s1.a + d1 * t.coerceIn(0.0, 1.0), tau)
            if (ip != s1.a && ip != s1.b) s1.splits.add(ip)
            if (ip != s2.a && ip != s2.b) s2.splits.add(ip)
            return
        }
        // Parallel. Collinear within tolerance means the edges may overlap.
        if (abs((s2.a - s1.a).cross(d1)) / l1 > tau) return
        for (p in listOf(s2.a, s2.b)) {
            if (p != s1.a && p != s1.b && pointSegmentDistance(p, s1.a, s1.b) <= tau) {
                s1.splits.add(p)
            }
        }
        for (p in listOf(s1.a, s1.b)) {
            if (p != s2.a && p != s2.b && pointSegmentDistance(p, s2.a, s2.b) <= tau) {
                s2.splits.add(p)
            }
        }
    }

    private fun pointSegmentDistance(p: Pt, a: Pt, b: Pt): Double {
        val ab = b - a
        val l2 = ab.dot(ab)
        if (l2 == 0.0) return p.distanceTo(a)
        var t = (p - a).dot(ab) / l2
        if (t < 0.0) t = 0.0 else if (t > 1.0) t = 1.0
        return p.distanceTo(a + ab * t)
    }

    /** Winding number of [shape] around [p]. Non-zero means inside. */
    private fun winding(shape: List<List<Pt>>, p: Pt): Int {
        var wn = 0
        for (ring in shape) {
            val n = ring.size
            if (n < 3) continue
            var j = n - 1
            for (i in 0 until n) {
                val a = ring[j]
                val b = ring[i]
                if (a.y <= p.y) {
                    if (b.y > p.y && (b - a).cross(p - a) > 0) wn++
                } else {
                    if (b.y <= p.y && (b - a).cross(p - a) < 0) wn--
                }
                j = i
            }
        }
        return wn
    }

    /**
     * Walk the oriented boundary edges into closed rings. At a vertex where several
     * boundary edges meet, take the first one clockwise from the direction we came
     * from, which keeps each area's boundary separate where two areas touch.
     */
    private fun traceRings(boundary: List<Pair<Pt, Pt>>): Pair<List<List<Pt>>, Int> {
        val outgoing = HashMap<Pt, MutableList<Int>>()
        for ((i, e) in boundary.withIndex()) {
            outgoing.getOrPut(e.first) { ArrayList() }.add(i)
        }
        val used = BooleanArray(boundary.size)
        val rings = ArrayList<List<Pt>>()
        var open = 0

        for (start in boundary.indices) {
            if (used[start]) continue
            used[start] = true
            val ring = ArrayList<Pt>()
            ring.add(boundary[start].first)
            var cur = start
            var closed = false
            var guard = 0
            while (guard++ <= boundary.size + 1) {
                val to = boundary[cur].second
                ring.add(to)
                if (to == boundary[start].first) {
                    closed = true
                    break
                }
                val incoming = boundary[cur].second - boundary[cur].first
                val back = atan2(-incoming.y, -incoming.x)
                val candidates = outgoing[to] ?: break
                var bestIdx = -1
                var bestCw = Double.MAX_VALUE
                for (idx in candidates) {
                    if (used[idx]) continue
                    val d = boundary[idx].second - boundary[idx].first
                    if (d.len() <= 0.0) continue
                    var cw = back - atan2(d.y, d.x)
                    while (cw <= 0.0) cw += 2.0 * PI
                    while (cw > 2.0 * PI) cw -= 2.0 * PI
                    if (cw < bestCw) {
                        bestCw = cw
                        bestIdx = idx
                    }
                }
                if (bestIdx < 0) break
                used[bestIdx] = true
                cur = bestIdx
            }
            if (closed) {
                if (ring.size >= 4) {
                    val body = ring.subList(0, ring.size - 1).toList()
                    if (body.size >= 3) rings.add(body)
                }
            } else {
                open++
            }
        }
        return Pair(rings, open)
    }

    private fun assemble(rings: List<List<Pt>>, tau: Double, areaEps: Double): BoolResult {
        val kept = ArrayList<List<Pt>>()
        for (r in rings) {
            val c = cleanRing(r, tau)
            if (c.size < 3) continue
            if (abs(signedArea(c)) <= areaEps) continue
            kept.add(c)
        }
        if (kept.isEmpty()) return BoolResult(emptyList(), 0.0, 0.0)

        val outers = ArrayList<List<Pt>>()
        val holes = ArrayList<List<Pt>>()
        for (r in kept) {
            if (signedArea(r) > 0) outers.add(r) else holes.add(r)
        }
        val holesOf = Array(outers.size) { ArrayList<List<Pt>>() }
        val orphans = ArrayList<List<Pt>>()
        for (h in holes) {
            var bestIdx = -1
            var bestArea = Double.MAX_VALUE
            for (i in outers.indices) {
                val o = outers[i]
                val a = abs(signedArea(o))
                if (a < bestArea && ringContains(o, h)) {
                    bestArea = a
                    bestIdx = i
                }
            }
            if (bestIdx >= 0) holesOf[bestIdx].add(h) else orphans.add(h)
        }

        val polygons = ArrayList<Polygon>(outers.size + orphans.size)
        for (i in outers.indices) polygons.add(Polygon(outers[i], holesOf[i]))
        // Defensive: a hole with no outline around it is reported as an area of its own.
        for (o in orphans) polygons.add(Polygon(o.reversed()))

        var area = 0.0
        var perimeter = 0.0
        for (p in polygons) {
            for (r in p.rings) {
                area += signedArea(r)
                perimeter += ringLength(r)
            }
        }
        return BoolResult(polygons, area, perimeter)
    }

    // ---------------------------------------------------------------- input cleanup

    /**
     * Snap, drop repeated and collinear points, then orient every ring by how deeply it
     * is nested: even depth counter-clockwise, odd depth clockwise. That makes the
     * caller's winding order irrelevant.
     */
    private fun normalize(rings: List<List<Pt>>, tau: Double): List<List<Pt>> {
        val cleaned = ArrayList<List<Pt>>()
        for (r in rings) {
            val c = cleanRing(r, tau)
            if (c.size >= 3 && abs(signedArea(c)) > tau * tau) cleaned.add(c)
        }
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.size == 1) return listOf(toCcw(cleaned[0]))

        val areas = cleaned.map { abs(signedArea(it)) }
        val out = ArrayList<List<Pt>>(cleaned.size)
        for (i in cleaned.indices) {
            var depth = 0
            for (j in cleaned.indices) {
                if (i == j) continue
                if (areas[j] <= areas[i]) continue
                if (ringContains(cleaned[j], cleaned[i])) depth++
            }
            out.add(if (depth % 2 == 0) toCcw(cleaned[i]) else toCw(cleaned[i]))
        }
        return out
    }

    private fun cleanRing(input: List<Pt>, tau: Double): List<Pt> {
        val pts = ArrayList<Pt>()
        for (p in input) {
            if (!p.isFinite) continue
            val s = snap(p, tau)
            if (pts.isEmpty() || pts[pts.size - 1] != s) pts.add(s)
        }
        while (pts.size > 1 && pts[0] == pts[pts.size - 1]) pts.removeAt(pts.size - 1)
        if (pts.size < 3) return emptyList()

        var changed = true
        while (changed && pts.size >= 3) {
            changed = false
            val n = pts.size
            for (i in 0 until n) {
                val prev = pts[(i - 1 + n) % n]
                val cur = pts[i]
                val next = pts[(i + 1) % n]
                val v1 = cur - prev
                val v2 = next - cur
                val l1 = v1.len()
                val l2 = v2.len()
                if (l1 < tau || l2 < tau) {
                    pts.removeAt(i)
                    changed = true
                    break
                }
                if (abs(v1.cross(v2)) <= 1e-12 * l1 * l2 && v1.dot(v2) > 0) {
                    pts.removeAt(i)
                    changed = true
                    break
                }
            }
        }
        return if (pts.size >= 3) pts else emptyList()
    }

    private fun toCcw(ring: List<Pt>): List<Pt> =
        if (signedArea(ring) < 0) ring.reversed() else ring

    private fun toCw(ring: List<Pt>): List<Pt> =
        if (signedArea(ring) > 0) ring.reversed() else ring

    private fun ringContains(outer: List<Pt>, inner: List<Pt>): Boolean {
        var inside = 0
        var outside = 0
        for (p in inner) {
            if (winding(listOf(outer), p) != 0) inside++ else outside++
        }
        if (inside > 0) return true
        if (outside > 0) return false
        return abs(signedArea(outer)) > abs(signedArea(inner))
    }

    // ---------------------------------------------------------------- small helpers

    private fun snap(p: Pt, tau: Double): Pt = Pt(round(p.x / tau) * tau, round(p.y / tau) * tau)

    private fun canonical(a: Pt, b: Pt): Pair<Pt, Pt> =
        if (a.x < b.x || (a.x == b.x && a.y < b.y)) Pair(a, b) else Pair(b, a)

    private fun maxAbs(rings: List<List<Pt>>): Double {
        var m = 0.0
        for (r in rings) for (p in r) {
            if (!p.isFinite) continue
            m = max(m, abs(p.x))
            m = max(m, abs(p.y))
        }
        return m
    }
}
