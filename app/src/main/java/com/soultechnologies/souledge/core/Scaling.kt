package com.soultechnologies.souledge.core

/**
 * Scaling a whole plan by one factor, which is what a known length on a photo
 * gives him: the door is 90 cm, so everything on the drawing is multiplied by the
 * same number. Heights are left alone - a photo of a plan says nothing about how
 * tall a wall is - and so is the drop, which is a site decision, not a measurement.
 */
object Scaling {

    fun rooms(rooms: List<Room>, k: Double): List<Room> {
        if (k <= 0.0 || k == 1.0) return rooms
        fun s(cm: Int): Int = Math.round(cm * k).toInt()
        return rooms.map { r ->
            r.copy(
                lengthCm = s(r.lengthCm),
                widthCm = s(r.widthCm),
                xCm = s(r.xCm),
                yCm = s(r.yCm),
                coveBandCm = s(r.coveBandCm),
                outline = r.outline?.map { pt -> Pt(pt.xCm * k, pt.yCm * k) },
                obstacles = r.obstacles.map { o ->
                    o.copy(xCm = s(o.xCm), yCm = s(o.yCm), wCm = s(o.wCm), hCm = s(o.hCm))
                },
                openings = r.openings.map { o -> o.copy(widthCm = s(o.widthCm), offsetCm = s(o.offsetCm)) }
            )
        }
    }

    /** The factor a known length sets: how many new centimetres per old one. */
    fun factor(oldCmPerPx: Double, newCmPerPx: Double): Double =
        if (oldCmPerPx <= 0.0) 1.0 else newCmPerPx / oldCmPerPx
}
