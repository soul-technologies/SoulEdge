package com.soultechnologies.souledge.core

/**
 * The perspective of one plane in a photo.
 *
 * Four points he taps, in order around a rectangle he knows, are enough to describe
 * how that rectangle sits in the picture. From those four pairs this solves the
 * mapping between the plane's centimetres and the photo's pixels, both ways - which
 * is what lets his drawing lie on the ceiling in the picture, and lets a finger on
 * the picture land on a real centimetre.
 *
 * This is arithmetic, not recognition: the app never guesses where the ceiling is.
 */
class Homography private constructor(private val m: DoubleArray) {

    /** The photo pixel for a point on the plane, in the plane's own centimetres. */
    fun toPhoto(p: Pt): Pt {
        val d = m[6] * p.xCm + m[7] * p.yCm + m[8]
        if (Math.abs(d) < 1e-9) return Pt(0.0, 0.0)
        return Pt(
            (m[0] * p.xCm + m[1] * p.yCm + m[2]) / d,
            (m[3] * p.xCm + m[4] * p.yCm + m[5]) / d
        )
    }

    /** The point on the plane under a photo pixel. */
    fun toPlane(px: Double, py: Double): Pt {
        val inv = inverse() ?: return Pt(0.0, 0.0)
        val d = inv[6] * px + inv[7] * py + inv[8]
        if (Math.abs(d) < 1e-9) return Pt(0.0, 0.0)
        return Pt(
            (inv[0] * px + inv[1] * py + inv[2]) / d,
            (inv[3] * px + inv[4] * py + inv[5]) / d
        )
    }

    fun inverse(): DoubleArray? = invert3(m)

    companion object {
        /** The plane seen straight on: no perspective at all. */
        fun identity(): Homography = Homography(doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0))

        /**
         * The mapping from four points on the plane to the four pixels he tapped, in
         * the same order around the rectangle. Null when the points are degenerate
         * (three in a line, or two on top of each other), because there is no honest
         * perspective to solve then.
         */
        fun fromFourPoints(plane: List<Pt>, photo: List<Pt>): Homography? {
            if (plane.size != 4 || photo.size != 4) return null
            val a = DoubleArray(64) { 0.0 }
            val b = DoubleArray(8) { 0.0 }
            for (i in 0 until 4) {
                val x = plane[i].xCm
                val y = plane[i].yCm
                val u = photo[i].xCm
                val v = photo[i].yCm
                val r1 = i * 2
                a[r1 * 8 + 0] = x; a[r1 * 8 + 1] = y; a[r1 * 8 + 2] = 1.0
                a[r1 * 8 + 6] = -u * x; a[r1 * 8 + 7] = -u * y
                b[r1] = u
                val r2 = r1 + 1
                a[r2 * 8 + 3] = x; a[r2 * 8 + 4] = y; a[r2 * 8 + 5] = 1.0
                a[r2 * 8 + 6] = -v * x; a[r2 * 8 + 7] = -v * y
                b[r2] = v
            }
            val h = solve8(a, b) ?: return null
            return Homography(doubleArrayOf(h[0], h[1], h[2], h[3], h[4], h[5], h[6], h[7], 1.0))
        }

        /**
         * A plane he dragged, pinched and twisted by hand: where its middle sits on
         * the photo, how big it is there, and how far it is turned.
         */
        fun byHand(centrePx: Pt, pxPerCm: Double, turnDeg: Double): Homography {
            val r = Math.toRadians(turnDeg)
            val c = Math.cos(r) * pxPerCm
            val s = Math.sin(r) * pxPerCm
            // x' = centre + R * scale * p
            val tx = centrePx.xCm - (c * 0.0 - s * 0.0)
            val ty = centrePx.yCm - (s * 0.0 + c * 0.0)
            return Homography(doubleArrayOf(c, -s, tx, s, c, ty, 0.0, 0.0, 1.0))
        }

        /** Gaussian elimination with partial pivoting, for the 8 unknowns of a plane. */
        private fun solve8(a: DoubleArray, b: DoubleArray): DoubleArray? {
            val n = 8
            val m = Array(n) { r -> DoubleArray(n + 1) { c -> if (c < n) a[r * n + c] else b[r] } }
            for (col in 0 until n) {
                var pivot = col
                for (r in col + 1 until n) if (Math.abs(m[r][col]) > Math.abs(m[pivot][col])) pivot = r
                if (Math.abs(m[pivot][col]) < 1e-12) return null
                val tmp = m[col]; m[col] = m[pivot]; m[pivot] = tmp
                val pv = m[col][col]
                for (c in col..n) m[col][c] /= pv
                for (r in 0 until n) {
                    if (r == col) continue
                    val f = m[r][col]
                    if (f == 0.0) continue
                    for (c in col..n) m[r][c] -= f * m[col][c]
                }
            }
            return DoubleArray(n) { m[it][n] }
        }

        private fun invert3(m: DoubleArray): DoubleArray? {
            val a = m[0]; val b = m[1]; val c = m[2]
            val d = m[3]; val e = m[4]; val f = m[5]
            val g = m[6]; val h = m[7]; val i = m[8]
            val det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g)
            if (Math.abs(det) < 1e-12) return null
            val k = 1.0 / det
            return doubleArrayOf(
                (e * i - f * h) * k, (c * h - b * i) * k, (b * f - c * e) * k,
                (f * g - d * i) * k, (a * i - c * g) * k, (c * d - a * f) * k,
                (d * h - e * g) * k, (b * g - a * h) * k, (a * e - b * d) * k
            )
        }
    }
}
