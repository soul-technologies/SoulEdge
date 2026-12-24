package com.soultechnologies.souledge.ui

import com.soultechnologies.souledge.core.Pt

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * What is under a finger in the 3D view.
 *
 * The tap is turned into a ray through the same camera the renderer uses, and the
 * ray is tested against the scene's own triangles - the same triangles on screen,
 * each one carrying the shape it belongs to. Picking this way can be proven on
 * numbers; asking the GPU what colour it drew under the finger cannot.
 */
object Pick3D {

    /**
     * The ray under a finger, as origin and direction in the scene's centimetres.
     * Both the picking and the 3D drawing read it, so the finger and the picture
     * can never disagree about where it landed.
     */
    fun ray(
        scene: Scene,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
        w: Int,
        h: Int,
        px: Float,
        py: Float
    ): FloatArray? {
        if (w <= 0 || h <= 0) return null
        val yaw = Math.toRadians(yawDeg.toDouble())
        val pitch = Math.toRadians(pitchDeg.toDouble())
        val dist = scene.radius * 3.4f / zoom.coerceIn(0.35f, 6f)
        val ex = scene.centerX + (dist * cos(pitch) * cos(yaw)).toFloat()
        val ey = scene.centerY + (dist * cos(pitch) * sin(yaw)).toFloat()
        val ez = scene.centerZ + (dist * sin(pitch)).toFloat()

        var fx = scene.centerX - ex
        var fy = scene.centerY - ey
        var fz = scene.centerZ - ez
        val fl = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-5f)
        fx /= fl; fy /= fl; fz /= fl
        var rx = fy
        var ry = -fx
        var rz = 0f
        val rl = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(1e-5f)
        rx /= rl; ry /= rl; rz /= rl
        val ux = ry * fz - rz * fy
        val uy = rz * fx - rx * fz
        val uz = rx * fy - ry * fx

        val tanHalf = tan(Math.toRadians(21.0)).toFloat()
        val aspect = w.toFloat() / h.toFloat()
        val ndcX = (px / w) * 2f - 1f
        val ndcY = 1f - (py / h) * 2f
        var dx = fx + rx * (ndcX * tanHalf * aspect) + ux * (ndcY * tanHalf)
        var dy = fy + ry * (ndcX * tanHalf * aspect) + uy * (ndcY * tanHalf)
        var dz = fz + rz * (ndcX * tanHalf * aspect) + uz * (ndcY * tanHalf)
        val dl = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
        dx /= dl; dy /= dl; dz /= dl
        return floatArrayOf(ex, ey, ez, dx, dy, dz)
    }

    /**
     * Where the finger meets the floor in 3D, in plan centimetres. This is the
     * point a corner is put at when he draws in 3D; null when the ray never meets
     * the floor (looking straight at the horizon).
     */
    fun groundPoint(
        scene: Scene,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
        w: Int,
        h: Int,
        px: Float,
        py: Float,
        floorZ: Float = 0f
    ): Pt? {
        val r = ray(scene, yawDeg, pitchDeg, zoom, w, h, px, py) ?: return null
        val dz = r[5]
        if (abs(dz) < 1e-6f) return null
        val t = (floorZ - r[2]) / dz
        if (t <= 0f) return null
        // A ray that runs almost level with the floor meets it miles away. That is a
        // finger pointing at the horizon, not a place to put a corner or a shape.
        if (t > scene.radius * 12f) return null
        return Pt((r[0] + r[3] * t).toDouble(), (r[1] + r[4] * t).toDouble())
    }

    /**
     * Where a point on the drawing lands on the screen, so a grip can be drawn on it
     * and found by a finger. The inverse of [ray], same camera, same numbers.
     */
    fun project(
        scene: Scene,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
        w: Int,
        h: Int,
        p: Pt
    ): Pair<Float, Float>? {
        val r = project3(
            scene, yawDeg, pitchDeg, zoom, w, h,
            p.xCm.toFloat(), p.yCm.toFloat(), 0f
        ) ?: return null
        return r[0] to r[1]
    }

    /**
     * The same camera as [project], for a point at any height: screen x, screen y,
     * and how far in front of the camera it is. The 2D viewport draws with this, so
     * the picture and the picking are the same geometry.
     */
    fun project3(
        scene: Scene,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
        w: Int,
        h: Int,
        xCm: Float,
        yCm: Float,
        zCm: Float
    ): FloatArray? {
        if (w <= 0 || h <= 0) return null
        val yaw = Math.toRadians(yawDeg.toDouble())
        val pitch = Math.toRadians(pitchDeg.toDouble())
        val dist = scene.radius * 3.4f / zoom.coerceIn(0.35f, 6f)
        val ex = scene.centerX + (dist * cos(pitch) * cos(yaw)).toFloat()
        val ey = scene.centerY + (dist * cos(pitch) * sin(yaw)).toFloat()
        val ez = scene.centerZ + (dist * sin(pitch)).toFloat()
        var fx = scene.centerX - ex
        var fy = scene.centerY - ey
        var fz = scene.centerZ - ez
        val fl = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-5f)
        fx /= fl; fy /= fl; fz /= fl
        var rx = fy
        var ry = -fx
        var rz = 0f
        val rl = sqrt(rx * rx + ry * ry + rz * rz).coerceAtLeast(1e-5f)
        rx /= rl; ry /= rl; rz /= rl
        val ux = ry * fz - rz * fy
        val uy = rz * fx - rx * fz
        val uz = rx * fy - ry * fx
        // The point in the camera's own axes.
        val px = xCm - ex
        val py = yCm - ey
        val pz = zCm - ez
        val cx = px * rx + py * ry + pz * rz
        val cy = px * ux + py * uy + pz * uz
        val cz = px * fx + py * fy + pz * fz
        if (cz <= 1e-4f) return null
        val tanHalf = tan(Math.toRadians(21.0)).toFloat()
        val aspect = w.toFloat() / h.toFloat()
        val ndcX = (cx / cz) / (tanHalf * aspect)
        val ndcY = (cy / cz) / tanHalf
        return floatArrayOf((ndcX + 1f) / 2f * w, (1f - ndcY) / 2f * h, cz)
    }

    fun pick(
        scene: Scene,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
        w: Int,
        h: Int,
        px: Float,
        py: Float
    ): String? {
        if (w <= 0 || h <= 0 || scene.tris.isEmpty()) return null
        val r = ray(scene, yawDeg, pitchDeg, zoom, w, h, px, py) ?: return null
        val ex = r[0]
        val ey = r[1]
        val ez = r[2]
        val dx = r[3]
        val dy = r[4]
        val dz = r[5]

        var best = Float.MAX_VALUE
        var bestId: String? = null
        for (t in scene.tris) {
            val d = intersect(ex, ey, ez, dx, dy, dz, t.p)
            if (d != null && d < best) {
                best = d
                bestId = t.roomId
            }
        }
        return bestId
    }

    /** Moller-Trumbore, one triangle. Null when the ray misses it. */
    private fun intersect(
        ox: Float,
        oy: Float,
        oz: Float,
        dx: Float,
        dy: Float,
        dz: Float,
        p: FloatArray
    ): Float? {
        val e1x = p[3] - p[0]
        val e1y = p[4] - p[1]
        val e1z = p[5] - p[2]
        val e2x = p[6] - p[0]
        val e2y = p[7] - p[1]
        val e2z = p[8] - p[2]
        val px = dy * e2z - dz * e2y
        val py = dz * e2x - dx * e2z
        val pz = dx * e2y - dy * e2x
        val det = e1x * px + e1y * py + e1z * pz
        if (abs(det) < 1e-6f) return null
        val inv = 1f / det
        val tx = ox - p[0]
        val ty = oy - p[1]
        val tz = oz - p[2]
        val u = (tx * px + ty * py + tz * pz) * inv
        if (u < 0f || u > 1f) return null
        val qx = ty * e1z - tz * e1y
        val qy = tz * e1x - tx * e1z
        val qz = tx * e1y - ty * e1x
        val v = (dx * qx + dy * qy + dz * qz) * inv
        if (v < 0f || u + v > 1f) return null
        val t = (e2x * qx + e2y * qy + e2z * qz) * inv
        return if (t > 0.01f) t else null
    }
}
