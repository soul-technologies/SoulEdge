package com.soultechnologies.souledge.core

/**
 * The mistake caught before the client sees it.
 *
 * Every check here reads the same takeoff the screens read, and every one of them
 * only says what looks wrong and where. Nothing is corrected and nothing is
 * blocked: he looks twice, or he decides the app is wrong and sends anyway.
 */
data class Warning(
    val id: String,
    val textAr: String,
    val textEn: String,
    /** The shape the warning is about, so a tap can open it. */
    val roomId: String? = null
)

object Sanity {

    /** A wall under this height is usually a typo, not a design. */
    const val MIN_WALL_HEIGHT_CM = 200

    /** Above this, a single shape is more likely a mistyped dimension than a hall. */
    const val BIG_SHAPE_M2 = 100.0

    fun warnings(project: Project, prices: Prices): List<Warning> {
        val out = ArrayList<Warning>()
        val rooms = project.rooms
        val byId = rooms.associateBy { it.id }

        fun name(r: Room): String = r.name.ifBlank { "شكل" }

        // A shape bigger than the shape it sits inside.
        rooms.forEach { r ->
            val parent = r.parentId?.let { byId[it] } ?: return@forEach
            val own = Calc.grossArea(r)
            val holder = Calc.grossArea(parent)
            if (holder > 0.0 && own > holder + 0.01) {
                out.add(
                    Warning(
                        id = "nested-bigger-" + r.id,
                        textAr = "«${name(r)}» مساحته أكبر من «${name(parent)}» اللي هو جوّاه — راجع المقاسات",
                        textEn = "\"${name(r)}\" is bigger than the shape it sits inside, \"${name(parent)}\"",
                        roomId = r.id
                    )
                )
            }
        }

        // A drawn outline that crosses itself: the area cannot be trusted.
        rooms.forEach { r ->
            val outline = r.outline
            if (r.shape == ShapeKind.POLY && outline != null && outline.size >= 4 && !Layout.isSimple(outline)) {
                out.add(
                    Warning(
                        id = "self-cross-" + r.id,
                        textAr = "«${name(r)}» الرسمة بتتقاطع مع نفسها — المساحة مش مضمونة، عدّل النقط",
                        textEn = "\"${name(r)}\" crosses itself - the area cannot be trusted, fix the points",
                        roomId = r.id
                    )
                )
            }
        }

        // An obstacle that eats most of its shape.
        rooms.forEach { r ->
            val area = Calc.grossArea(r)
            if (area <= 0.0) return@forEach
            r.obstacles.forEach { o ->
                if (o.areaM2 > area * 0.5) {
                    out.add(
                        Warning(
                            id = "obstacle-big-" + r.id + "-" + o.id,
                            textAr = "«${o.name.ifBlank { "عائق" }}» في «${name(r)}» بياخد أكتر من نص الشكل — راجع مقاسه",
                            textEn = "An obstacle in \"${name(r)}\" covers more than half the shape",
                            roomId = r.id
                        )
                    )
                }
            }
        }

        // A wall shorter than a wall can be.
        rooms.filter { !it.type.isCeiling }.forEach { r ->
            if (r.heightCm in 1 until MIN_WALL_HEIGHT_CM) {
                out.add(
                    Warning(
                        id = "wall-low-" + r.id,
                        textAr = "«${name(r)}» ارتفاعها ${r.heightCm} سم — الحيطة عادةً أعلى من مترين",
                        textEn = "\"${name(r)}\" is ${r.heightCm} cm high - a wall is usually above 2 m",
                        roomId = r.id
                    )
                )
            }
        }

        // A single shape that is implausibly large.
        rooms.forEach { r ->
            val area = Calc.netArea(r, rooms)
            if (area > BIG_SHAPE_M2) {
                out.add(
                    Warning(
                        id = "huge-" + r.id,
                        textAr = "«${name(r)}» مساحتها ${Fmt.n1(area)} م² — كبيرة، راجع المقاسات",
                        textEn = "\"${name(r)}\" is ${Fmt.n1(area)} m² - check the dimensions",
                        roomId = r.id
                    )
                )
            }
        }

        // A quantity of zero where boards are expected.
        if (rooms.isNotEmpty()) {
            val lines = Calc.aggregate(project.takeoffs)
            val boards = lines.firstOrNull { it.key == "boards" }
            if (boards == null || boards.salePieces == 0) {
                out.add(
                    Warning(
                        id = "no-boards",
                        textAr = "الكمية صفر: مفيش ألواح في القايمة. راجع المقاسات أو الفتحات",
                        textEn = "Zero boards in the buy list - check the dimensions or the openings"
                    )
                )
            }
            if (lines.isNotEmpty() && lines.all { it.salePieces == 0 }) {
                out.add(
                    Warning(
                        id = "all-zero",
                        textAr = "كل الكميات صفر — المقاسات أو الفتحات شايلة الشغل كله",
                        textEn = "Every quantity is zero - the dimensions or the openings have taken it all"
                    )
                )
            }
        }

        // A total of zero while the job has material in it.
        if (rooms.isNotEmpty() && project.cost(prices) == 0.0) {
            out.add(
                Warning(
                    id = "no-prices",
                    textAr = "الإجمالي صفر: الأسعار ناقصة. العرض هيطلع من غير فلوس",
                    textEn = "The total is zero because the prices are missing - the quote would go out empty"
                )
            )
        }

        return out
    }
}
