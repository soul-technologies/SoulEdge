package com.soultechnologies.souledge.core

import kotlin.math.max
import kotlin.math.min

/**
 * The four detail pieces he can put on a shape. Each one is a piece of board work
 * that the shape's own numbers decide, so nothing here is guessed: the sizes are
 * his, and the quantity is the arithmetic on them.
 */
enum class DetailKind {
    /** A cove running along one edge of the shape. */
    COVE,

    /** A centre panel pulled in from every edge by the amount he types. */
    TIGHT_CENTRE,

    /** Steps stacked around the shape, each one a drop he sets. */
    STEPPED_DECOR,

    /** A partition along one edge, with a door opening he sets. */
    PARTITION_DOOR
}

/**
 * One detail piece on a shape. [widthCm] is the piece's own width (a cove band, how
 * far a centre panel pulls in, a partition's height); [dropCm] is how far it drops,
 * which is the face that gets boarded.
 */
data class Detail(
    val id: String,
    val kind: DetailKind = DetailKind.COVE,
    /** Which edge of the shape it runs along, from the shape's own outline. */
    val edge: Int = 0,
    val widthCm: Int = 60,
    val dropCm: Int = 20,
    /** Stepped decor: how many steps. */
    val levels: Int = 2,
    /** Partition: the door opening, in cm. Zero means a solid partition. */
    val doorCm: Int = 90
)

object Details {

    fun nameAr(kind: DetailKind): String = when (kind) {
        DetailKind.COVE -> "كوفة على حرف"
        DetailKind.TIGHT_CENTRE -> "وسط مشدود"
        DetailKind.STEPPED_DECOR -> "ديكور بدرجات"
        DetailKind.PARTITION_DOOR -> "فاصل بباب"
    }

    fun nameEn(kind: DetailKind): String = when (kind) {
        DetailKind.COVE -> "Cove on one edge"
        DetailKind.TIGHT_CENTRE -> "Tightened centre"
        DetailKind.STEPPED_DECOR -> "Stepped decor"
        DetailKind.PARTITION_DOOR -> "Partition with a door"
    }

    /** The shape's own outline, so a detail follows a drawn shape and not a box. */
    private fun outline(room: Room): List<Pt> = Shapes.outline(room)

    /** How long the edge this detail sits on is, in metres. */
    fun edgeLengthM(room: Room, edge: Int): Double {
        val poly = outline(room)
        if (poly.size < 2) return 0.0
        val i = ((edge % poly.size) + poly.size) % poly.size
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        return Math.hypot(b.xCm - a.xCm, b.yCm - a.yCm) / 100.0
    }

    /** The shape's box, from its own outline. */
    private fun spanCm(room: Room): Pair<Double, Double> {
        val poly = outline(room)
        if (poly.isEmpty()) return 0.0 to 0.0
        return poly.maxOf { it.xCm } to poly.maxOf { it.yCm }
    }

    /**
     * The board area this detail adds, in m², from his numbers only. A partition's
     * door comes off it, because a doorway is not boarded.
     */
    fun areaM2(room: Room, d: Detail): Double {
        val w = d.widthCm / 100.0
        val drop = d.dropCm / 100.0
        return when (d.kind) {
            DetailKind.COVE -> edgeLengthM(room, d.edge) * w
            DetailKind.TIGHT_CENTRE -> {
                val (sw, sh) = spanCm(room)
                val iw = max(0.0, sw - 2.0 * d.widthCm)
                val ih = max(0.0, sh - 2.0 * d.widthCm)
                iw * ih / 10000.0
            }
            DetailKind.STEPPED_DECOR -> {
                val n = d.levels.coerceIn(1, 10)
                n * Calc.polyPerimeterM(outline(room)) * drop
            }
            DetailKind.PARTITION_DOOR -> {
                val len = edgeLengthM(room, d.edge)
                val door = (d.doorCm / 100.0) * w
                max(0.0, len * w - door)
            }
        }
    }

    /** The arithmetic under the number, so he can read where it came from. */
    fun steps(room: Room, d: Detail): List<Step> {
        val w = d.widthCm / 100.0
        val drop = d.dropCm / 100.0
        val area = areaM2(room, d)
        return when (d.kind) {
            DetailKind.COVE -> listOf(
                Step("الحرف", "Edge", Fmt.n2(edgeLengthM(room, d.edge)), "م", "m"),
                Step("عرض الكوفة", "Cove width", Fmt.n2(w), "م", "m"),
                Step("المساحة", "Area", "${Fmt.n2(edgeLengthM(room, d.edge))} × ${Fmt.n2(w)} = ${Fmt.n2(area)}", "م²", "m²")
            )
            DetailKind.TIGHT_CENTRE -> {
                val (sw, sh) = spanCm(room)
                val iw = max(0.0, sw - 2.0 * d.widthCm) / 100.0
                val ih = max(0.0, sh - 2.0 * d.widthCm) / 100.0
                listOf(
                    Step("تضييق من كل ناحية", "Pulled in", Fmt.n2(w), "م", "m"),
                    Step("الوسط", "The centre", "${Fmt.n2(iw)} × ${Fmt.n2(ih)} = ${Fmt.n2(area)}", "م²", "m²")
                )
            }
            DetailKind.STEPPED_DECOR -> {
                val n = d.levels.coerceIn(1, 10)
                val p = Calc.polyPerimeterM(outline(room))
                listOf(
                    Step("المحيط", "Perimeter", Fmt.n2(p), "م", "m"),
                    Step("عدد الدرجات", "Steps", "$n", "درجة", "steps"),
                    Step("ارتفاع الدرجة", "Step drop", Fmt.n2(drop), "م", "m"),
                    Step("المساحة", "Area", "${Fmt.n2(p)} × $n × ${Fmt.n2(drop)} = ${Fmt.n2(area)}", "م²", "m²")
                )
            }
            DetailKind.PARTITION_DOOR -> {
                val len = edgeLengthM(room, d.edge)
                val door = (d.doorCm / 100.0) * w
                listOf(
                    Step("طول الفاصل", "Partition length", Fmt.n2(len), "م", "m"),
                    Step("ارتفاع الفاصل", "Partition height", Fmt.n2(w), "م", "m"),
                    Step("الباب", "The door", "${Fmt.n2(d.doorCm / 100.0)} × ${Fmt.n2(w)} = ${Fmt.n2(door)}", "م²", "m²"),
                    Step("المساحة", "Area", "${Fmt.n2(len)} × ${Fmt.n2(w)} - ${Fmt.n2(door)} = ${Fmt.n2(area)}", "م²", "m²")
                )
            }
        }
    }

    /** Every detail on a shape, added up, for the plan's own summary. */
    fun totalM2(room: Room): Double = room.details.sumOf { areaM2(room, it) }

    /** A fresh detail of a kind, with numbers he can change straight away. */
    fun fresh(kind: DetailKind, index: Int): Detail = Detail(
        id = "det-" + System.currentTimeMillis() + "-" + index,
        kind = kind,
        widthCm = if (kind == DetailKind.PARTITION_DOOR) 260 else 60,
        dropCm = 20,
        levels = 2
    )
}
