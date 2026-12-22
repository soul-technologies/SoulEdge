package com.soultechnologies.souledge.core

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

/** Number formatting that never depends on the phone locale. */
object Fmt {
    fun n(x: Double, decimals: Int = 2): String {
        if (x.isNaN() || x.isInfinite()) return "0"
        val f = Math.pow(10.0, decimals.toDouble())
        val r = Math.round(x * f) / f
        var s = String.format(java.util.Locale.US, "%.${decimals}f", r)
        if (s.contains('.')) {
            s = s.trimEnd('0')
            if (s.endsWith('.')) s = s.dropLast(1)
        }
        return s
    }

    fun n0(x: Double) = n(x, 0)
    fun n1(x: Double) = n(x, 1)
    fun n2(x: Double) = n(x, 2)
    fun n3(x: Double) = n(x, 3)
    fun n4(x: Double) = n(x, 4)

    /** Money in whole pounds with thousands separators. */
    fun egp(x: Double): String {
        val rounded = x.roundToLong()
        val s = rounded.toString()
        val neg = s.startsWith("-")
        val digits = if (neg) s.drop(1) else s
        val sb = StringBuilder()
        digits.reversed().forEachIndexed { i, c ->
            if (i > 0 && i % 3 == 0) sb.append(',')
            sb.append(c)
        }
        return (if (neg) "-" else "") + sb.reverse().toString()
    }
}

/**
 * One step of the arithmetic behind a line, laid out so it reads the same way in
 * Arabic and in English: the label is Arabic, the expression is plain digits and
 * symbols in reading order, and the unit sits in its own column. Mixing all three
 * in one sentence is what makes an equation read backwards on an RTL screen.
 */
data class Step(
    val labelAr: String,
    val labelEn: String,
    val expr: String,
    val unitAr: String = "",
    val unitEn: String = ""
)

/** One line of the takeoff: what was calculated, and what to actually buy. */
data class TakeoffLine(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val unitAr: String,
    val unitEn: String,
    /** Before waste. */
    val rawExact: Double,
    /** After waste: the exact quantity the money is based on. */
    val exact: Double,
    val saleUnitAr: String,
    val saleUnitEn: String,
    /** How much of one sale unit holds: 1 piece, 3 m, 1000 screws, 50 m, 25 kg. */
    val packSize: Double,
    val salePieces: Int,
    val priceKey: String,
    val steps: List<Step>,
    /** True when the contractor replaced the calculated quantity with his own. */
    val overridden: Boolean = false,
    /** What the calculation said, kept so the override never hides the reasoning. */
    val calculatedPieces: Int = 0,
    /** Non-null when the coefficient is the contractor's own number, not one we could source. */
    val ownNumberAr: String? = null,
    val ownNumberEn: String? = null,
    val order: Int = 99
)

data class Takeoff(
    val areaM2: Double,
    val perimeterM: Double,
    val lines: List<TakeoffLine>,
    val wastePercent: Int,
    val workType: WorkType,
    val faces: Int,
    val layers: Int,
    val hangerPoints: Double,
    val omegaSpacingCm: Int,
    val cdSpacingCm: Int
) {
    fun line(key: String): TakeoffLine? = lines.firstOrNull { it.key == key }

    fun cost(prices: Prices): Double =
        lines.sumOf { it.salePieces.toDouble() * prices.price(it.priceKey) }

    fun unpriced(prices: Prices): List<TakeoffLine> = lines.filter { !prices.has(it.priceKey) }
}

object Calc {

    fun polyAreaM2(poly: List<Pt>): Double {
        if (poly.size < 3) return 0.0
        var s = 0.0
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            s += a.xCm * b.yCm - b.xCm * a.yCm
        }
        return abs(s) / 2.0 / 10000.0
    }

    fun polyPerimeterM(poly: List<Pt>): Double {
        if (poly.size < 2) return 0.0
        var s = 0.0
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            s += Math.hypot(b.xCm - a.xCm, b.yCm - a.yCm)
        }
        return s / 100.0
    }

    /** The shape's own geometry, before any opening is taken off it. */
    fun geometryArea(room: Room): Double {
        val outline = room.outline
        // A shape he bent by hand is billed as he drew it, not as the preset it
        // started from.
        if (outline != null && outline.size >= 3) return polyAreaM2(outline)
        if (room.shape != ShapeKind.POLY && room.shape != ShapeKind.RECT) return Shapes.areaM2(room)
        if (room.type == WorkType.CURVE && room.arcLengthCm > 0) {
            return (room.arcLengthCm / 100.0) * (room.widthCm / 100.0)
        }
        val l = room.lengthCm / 100.0
        val other = if (room.type.isCeiling) room.widthCm / 100.0 else room.heightCm / 100.0
        return l * other
    }

    /** What the doors and windows take off the shape. */
    fun openingsArea(room: Room): Double = room.openings.sumOf { it.areaM2 }

    /** What the columns and obstacles take off it, and only the ones he switched on. */
    fun obstacleArea(room: Room): Double = room.obstacles.filter { it.deduct }.sumOf { it.areaM2 }

    /**
     * What the shape covers, with the openings taken off. The geometry comes from
     * [geometryArea], so a circle, a triangle, a stepped run or an arc is billed
     * from its own numbers and never from the box around it.
     */
    fun area(room: Room): Double = max(0.0, geometryArea(room) - openingsArea(room))

    fun perimeter(room: Room): Double {
        val outline = room.outline
        if (outline != null && outline.size >= 3) return polyPerimeterM(outline)
        if (room.shape != ShapeKind.POLY && room.shape != ShapeKind.RECT) return Shapes.perimeterM(room)
        if (room.type == WorkType.CURVE && room.arcLengthCm > 0) return room.arcLengthCm / 100.0
        val l = room.lengthCm / 100.0
        val other = if (room.type.isCeiling) room.widthCm / 100.0 else room.heightCm / 100.0
        return 2.0 * (l + other)
    }

    /** Width of the room in cm, from the drawn outline when there is one. */
    fun spanCm(room: Room): Double =
        room.outline?.takeIf { it.size >= 3 }?.maxOf { it.xCm } ?: room.lengthCm.toDouble()

    /** Depth of the room in cm, from the drawn outline when there is one. */
    fun depthCm(room: Room): Double = room.outline?.takeIf { it.size >= 3 }?.maxOf { it.yCm }
        ?: (if (room.type.isCeiling) room.widthCm else room.heightCm).toDouble()

    private fun pieces(exact: Double, pack: Double): Int =
        if (pack <= 0.0) 0 else ceil(exact / pack - 1e-9).toInt()

    private fun cut(totalMetres: Double, lengthM: Double): Int =
        if (lengthM <= 0.0) 0 else ceil(totalMetres / lengthM - 1e-9).toInt()

    /**
     * The shape's own area from its geometry, before anything nested inside it.
     * [area] stays the gross area so old numbers and tests keep their meaning.
     */
    fun grossArea(room: Room): Double = area(room)

    /** The shapes that sit directly inside [room]. */
    fun children(rooms: List<Room>, room: Room): List<Room> =
        rooms.filter { it.id != room.id && it.parentId == room.id }

    /**
     * What the shapes nested inside [room] take off it: only the ones he set to
     * deduct. A shape counted on its own takes nothing off its parent.
     */
    fun deduction(room: Room, rooms: List<Room>): Double =
        children(rooms, room).filter { it.deductFromParent }.sumOf { grossArea(it) }

    /**
     * What the shape bills: its own area, minus what the shapes inside it take off,
     * minus the columns he switched on, never below zero.
     */
    fun netArea(room: Room, rooms: List<Room>): Double =
        max(0.0, grossArea(room) - deduction(room, rooms) - obstacleArea(room))

    /** True when [parentId] can hold [childId] without making a loop. */
    fun canBeParent(rooms: List<Room>, childId: String, parentId: String?): Boolean {
        if (parentId == null) return true
        if (parentId == childId) return false
        val byId = rooms.associateBy { it.id }
        if (!byId.containsKey(parentId)) return false
        var walk = byId[parentId]
        var guard = 0
        while (walk != null && guard < 200) {
            guard++
            if (walk.id == childId) return false
            walk = walk.parentId?.let { byId[it] }
        }
        return true
    }

    /** Every shape's takeoff, each with what is nested inside it taken off first. */
    fun projectTakeoffs(rooms: List<Room>): List<Takeoff> =
        rooms.map { room ->
            val off = deduction(room, rooms) + obstacleArea(room)
            val label = children(rooms, room).filter { it.deductFromParent }
                .joinToString("، ") { if (it.name.isBlank()) "شكل" else it.name }
            takeoff(room, netArea(room, rooms), off, label.ifBlank { null })
        }

    fun takeoff(room: Room): Takeoff = takeoff(room, netArea(room, listOf(room)), 0.0, null)

    /**
     * One shape's takeoff. [netM2] is what it bills and [deductedM2] is what the
     * shapes nested inside it took off, shown in the steps so the arithmetic reads.
     */
    fun takeoff(room: Room, netM2: Double, deductedM2: Double, deductLabel: String?): Takeoff {
        val a = netM2
        val p = perimeter(room)
        val wf = 1.0 + room.wastePercent / 100.0
        val faces = room.faces
        val layers = room.layers
        val pl = room.profileLengths
        val pk = room.packs
        val lines = mutableListOf<TakeoffLine>()

        fun areaStep(): Step {
            val geo = geometryArea(room)
            val ops = openingsArea(room)
            val obs = obstacleArea(room)
            val pieces = ArrayList<String>()
            pieces.add(Fmt.n2(geo))
            if (ops > 0.0) {
                val n = room.openings.sumOf { it.count }
                pieces.add("- ${Fmt.n2(ops)} (" + (if (n == 1) "فتحة" else "$n فتحات") + ")")
            }
            if (deductedM2 > 0.0) {
                pieces.add("- ${Fmt.n2(deductedM2)}" + (if (deductLabel != null) " ($deductLabel)" else ""))
            }
            if (obs > 0.0) {
                val n = room.obstacles.count { it.deduct }
                pieces.add("- ${Fmt.n2(obs)} (" + (if (n == 1) "عائق" else "$n عوائق") + ")")
            }
            val expr = if (pieces.size == 1) {
                if (room.type == WorkType.CURVE && room.arcLengthCm > 0 && room.outline == null) {
                    "${Fmt.n2(room.arcLengthCm / 100.0)} × ${Fmt.n2(room.widthCm / 100.0)} = ${Fmt.n2(a)}"
                } else {
                    Fmt.n2(a)
                }
            } else {
                pieces.joinToString(" ") + " = " + Fmt.n2(a)
            }
            return Step("المساحة", "Area", expr, "م²", "m²")
        }
        fun wasteStep(from: Double, unitAr: String, unitEn: String): Step = Step(
            "بعد الهدر ${room.wastePercent}%",
            "After ${room.wastePercent}% waste",
            "${Fmt.n2(from)} × ${Fmt.n2(wf)} = ${Fmt.n2(from * wf)}",
            unitAr,
            unitEn
        )

        fun add(
            key: String,
            nameAr: String,
            nameEn: String,
            unitAr: String,
            unitEn: String,
            raw: Double,
            pack: Double,
            saleAr: String,
            saleEn: String,
            priceKey: String,
            steps: List<Step>,
            ownAr: String? = null,
            ownEn: String? = null,
            order: Int = 99
        ) {
            val exact = raw * wf
            lines += TakeoffLine(
                key = key,
                nameAr = nameAr,
                nameEn = nameEn,
                unitAr = unitAr,
                unitEn = unitEn,
                rawExact = raw,
                exact = exact,
                saleUnitAr = saleAr,
                saleUnitEn = saleEn,
                packSize = pack,
                salePieces = pieces(exact, pack),
                priceKey = priceKey,
                steps = steps,
                ownNumberAr = ownAr,
                ownNumberEn = ownEn,
                order = order
            )
        }

        // ---------- ألواح ----------
        val bpm = room.boardSize.boardsPerM2
        val boardsRaw = a * bpm * layers * faces
        val boardSteps = mutableListOf<Step>()
        boardSteps += areaStep()
        boardSteps += Step(
            "اللوح",
            "Board",
            "${Fmt.n2(room.boardSize.wCm / 100.0)} × ${Fmt.n2(room.boardSize.hCm / 100.0)} = ${Fmt.n2(room.boardSize.areaM2)}",
            "م²",
            "m²"
        )
        boardSteps += Step(
            "لوح لكل متر",
            "Boards per m²",
            "1 ÷ ${Fmt.n2(room.boardSize.areaM2)} = ${Fmt.n3(bpm)}",
            "لوح/م²",
            "board/m²"
        )
        val boardExpr = StringBuilder("${Fmt.n2(a)} × ${Fmt.n3(bpm)}")
        if (layers > 1) boardExpr.append(" × $layers")
        if (faces > 1) boardExpr.append(" × $faces")
        boardSteps += Step(
            "قبل الهدر",
            "Before waste",
            "$boardExpr = ${Fmt.n2(boardsRaw)}",
            "لوح",
            "boards"
        )
        boardSteps += wasteStep(boardsRaw, "لوح", "boards")
        boardSteps += Step(
            "اللي هتشتريه",
            "You buy",
            "${Fmt.n2(boardsRaw * wf)} → ${pieces(boardsRaw * wf, 1.0)}",
            "لوح",
            "boards"
        )
        add(
            key = "boards",
            nameAr = "ألواح ${room.boardSize.wCm}×${room.boardSize.hCm}",
            nameEn = "Boards ${room.boardSize.wCm}×${room.boardSize.hCm}",
            unitAr = "لوح",
            unitEn = "boards",
            raw = boardsRaw,
            pack = 1.0,
            saleAr = "لوح",
            saleEn = "board",
            priceKey = MaterialKeys.boardKey(room.boardThicknessMm),
            steps = boardSteps,
            order = 1
        )

        // ---------- التفاصيل ----------
        room.details.forEachIndexed { i, d ->
            val m2 = Details.areaM2(room, d)
            if (m2 > 0.0) {
                val boardCount = m2 / room.boardSize.areaM2
                add(
                    key = "detail-$i",
                    nameAr = Details.nameAr(d.kind),
                    nameEn = Details.nameEn(d.kind),
                    unitAr = "لوح",
                    unitEn = "boards",
                    raw = boardCount,
                    pack = 1.0,
                    saleAr = "لوح",
                    saleEn = "board",
                    priceKey = MaterialKeys.boardKey(room.boardThicknessMm),
                    steps = Details.steps(room, d) + Step(
                        "ألواح",
                        "Boards",
                        "${Fmt.n2(m2)} ÷ ${Fmt.n2(room.boardSize.areaM2)} = ${Fmt.n2(boardCount)}",
                        "لوح",
                        "boards"
                    ) + wasteStep(boardCount, "لوح", "boards"),
                    ownAr = "مقاسات التفصيلة أرقامك أنت",
                    ownEn = "The detail's sizes are your numbers",
                    order = 60 + i
                )
            }
        }

        // ---------- بيت نور ----------
        if (room.type == WorkType.LIGHT_COVE) {
            val bandW = room.coveBandCm / 100.0
            val bandRaw = p * bandW
            val bandBoards = bandRaw / room.boardSize.areaM2
            add(
                key = "band_boards",
                nameAr = "ألواح وش البطن",
                nameEn = "Cove band boards",
                unitAr = "لوح",
                unitEn = "boards",
                raw = bandBoards,
                pack = 1.0,
                saleAr = "لوح",
                saleEn = "board",
                priceKey = MaterialKeys.boardKey(room.boardThicknessMm),
                steps = listOf(
                    Step("المحيط", "Perimeter", Fmt.n2(p), "م", "m"),
                    Step("مساحة البطن", "Band area", "${Fmt.n2(p)} × ${Fmt.n2(bandW)} = ${Fmt.n2(bandRaw)}", "م²", "m²"),
                    Step("ألواح البطن", "Band boards", "${Fmt.n2(bandRaw)} ÷ ${Fmt.n2(room.boardSize.areaM2)} = ${Fmt.n2(bandBoards)}", "لوح", "boards"),
                    wasteStep(bandBoards, "لوح", "boards")
                ),
                ownAr = "عرض البطن رقمك أنت",
                ownEn = "The band width is your number",
                order = 2
            )
            val batRaw = p * room.bataniaPerM
            add(
                key = "batania",
                nameAr = "بطنية",
                nameEn = "Cove frame",
                unitAr = "قطعة",
                unitEn = "pcs",
                raw = batRaw,
                pack = 1.0,
                saleAr = "قطعة",
                saleEn = "pc",
                priceKey = MaterialKeys.BATANIA,
                steps = listOf(
                    Step("المحيط", "Perimeter", Fmt.n2(p), "م", "m"),
                    Step("لكل متر", "Per metre", Fmt.n3(room.bataniaPerM), "قطعة/م", "pc/m"),
                    Step("الكمية", "Quantity", "${Fmt.n2(p)} × ${Fmt.n3(room.bataniaPerM)} = ${Fmt.n2(batRaw)}", "قطعة", "pcs")
                ),
                ownAr = "البحث ملقاش معامل للبطنية، فده رقمك أنت",
                ownEn = "No coefficient exists for the cove frame, so this is your number",
                order = 3
            )
            if (room.led.enabled) {
                // His switch, his numbers: the strip runs the cove's length and the
                // drivers are counted from the watts he says the strip draws.
                val spare = 1.0 + room.led.sparePercent / 100.0
                val stripRaw = p * spare
                val roll = if (room.led.rollM > 0.0) room.led.rollM else 5.0
                // The watts follow the strip he actually buys, spare included.
                val totalW = stripRaw * room.led.stripWPerM
                val drivers = if (room.led.driverW > 0.0) ceil(totalW / room.led.driverW - 1e-9).toInt() else 0
                add(
                    key = "led_strip",
                    nameAr = "شريط ليد",
                    nameEn = "LED strip",
                    unitAr = "م",
                    unitEn = "m",
                    raw = stripRaw,
                    pack = roll,
                    saleAr = "لفة ${Fmt.n1(roll)} م",
                    saleEn = "${Fmt.n1(roll)} m roll",
                    priceKey = MaterialKeys.LED_STRIP,
                    steps = listOf(
                        Step("المحيط", "Perimeter", Fmt.n2(p), "م", "m"),
                        Step("زيادة ${room.led.sparePercent}%", "${room.led.sparePercent}% extra", "${Fmt.n2(p)} × ${Fmt.n2(spare)} = ${Fmt.n2(stripRaw)}", "م", "m"),
                        Step("اللفات", "Rolls", "${Fmt.n2(stripRaw)} ÷ ${Fmt.n1(roll)} = ${cut(stripRaw, roll)}", "لفة", "rolls")
                    ),
                    ownAr = "طول الشريط وزيادته أرقامك أنت",
                    ownEn = "The strip length and the extra are your numbers",
                    order = 18
                )
                add(
                    key = "led_driver",
                    nameAr = "محول ليد",
                    nameEn = "LED driver",
                    unitAr = "قطعة",
                    unitEn = "pcs",
                    // The spare is already inside the strip length, so the driver
                    // line must not multiply the waste in again: dividing it back
                    // out leaves the exact count the watts ask for.
                    raw = if (wf > 0.0) drivers.toDouble() / wf else drivers.toDouble(),
                    pack = 1.0,
                    saleAr = "قطعة",
                    saleEn = "pc",
                    priceKey = MaterialKeys.LED_DRIVER,
                    steps = listOf(
                        Step("طول الشريط", "Strip length", Fmt.n2(stripRaw), "م", "m"),
                        Step("قدرة المتر", "Watts per metre", Fmt.n2(room.led.stripWPerM), "وات/م", "W/m"),
                        Step("إجمالي الوات", "Total watts", "${Fmt.n2(stripRaw)} × ${Fmt.n2(room.led.stripWPerM)} = ${Fmt.n2(totalW)}", "وات", "W"),
                        Step("قدرة المحول", "One driver carries", Fmt.n2(room.led.driverW), "وات", "W"),
                        Step("المحولات", "Drivers", "${Fmt.n2(totalW)} ÷ ${Fmt.n2(room.led.driverW)} = $drivers", "قطعة", "pcs")
                    ),
                    ownAr = "قدرة الشريط والمحول أرقامك أنت",
                    ownEn = "The strip and driver wattage are your numbers",
                    order = 19
                )
            }
        }

        if (room.type.isCeiling) {
            val omPerM2 = 1.0 / (room.omegaSpacingCm / 100.0)
            val omM = a * omPerM2
            add(
                key = "omega",
                nameAr = "أوميجا",
                nameEn = "Omega",
                unitAr = "م",
                unitEn = "m",
                raw = omM,
                pack = pl.omegaM,
                saleAr = "شريط ${Fmt.n1(pl.omegaM)} م",
                saleEn = "${Fmt.n1(pl.omegaM)} m length",
                priceKey = MaterialKeys.OMEGA,
                steps = listOf(
                    areaStep(),
                    Step("المسافة", "Spacing", Fmt.n2(room.omegaSpacingCm / 100.0), "م", "m"),
                    Step("لكل متر مربع", "Per m²", "1 ÷ ${Fmt.n2(room.omegaSpacingCm / 100.0)} = ${Fmt.n3(omPerM2)}", "م/م²", "m/m²"),
                    Step("قبل الهدر", "Before waste", "${Fmt.n2(a)} × ${Fmt.n3(omPerM2)} = ${Fmt.n2(omM)}", "م", "m"),
                    wasteStep(omM, "م", "m"),
                    Step("الشرايط", "Lengths", "${Fmt.n2(omM * wf)} ÷ ${Fmt.n1(pl.omegaM)} = ${cut(omM * wf, pl.omegaM)}", "شريط", "lengths")
                ),
                order = 4
            )
            val cdPerM2 = 1.0 / (room.cdSpacingCm / 100.0)
            val cdM = a * cdPerM2
            add(
                key = "cd",
                nameAr = "سي CD",
                nameEn = "CD profile",
                unitAr = "م",
                unitEn = "m",
                raw = cdM,
                pack = pl.cdM,
                saleAr = "شريط ${Fmt.n1(pl.cdM)} م",
                saleEn = "${Fmt.n1(pl.cdM)} m length",
                priceKey = MaterialKeys.CD,
                steps = listOf(
                    areaStep(),
                    Step("المسافة", "Spacing", Fmt.n2(room.cdSpacingCm / 100.0), "م", "m"),
                    Step("لكل متر مربع", "Per m²", "1 ÷ ${Fmt.n2(room.cdSpacingCm / 100.0)} = ${Fmt.n3(cdPerM2)}", "م/م²", "m/m²"),
                    Step("قبل الهدر", "Before waste", "${Fmt.n2(a)} × ${Fmt.n3(cdPerM2)} = ${Fmt.n2(cdM)}", "م", "m"),
                    wasteStep(cdM, "م", "m"),
                    Step("الشرايط", "Lengths", "${Fmt.n2(cdM * wf)} ÷ ${Fmt.n1(pl.cdM)} = ${cut(cdM * wf, pl.cdM)}", "شريط", "lengths")
                ),
                order = 5
            )
            add(
                key = "angle",
                nameAr = "زوي",
                nameEn = "Angle bead",
                unitAr = "م",
                unitEn = "m",
                raw = p,
                pack = pl.angleM,
                saleAr = "شريط ${Fmt.n1(pl.angleM)} م",
                saleEn = "${Fmt.n1(pl.angleM)} m length",
                priceKey = MaterialKeys.ANGLE,
                steps = listOf(
                    Step("المحيط", "Perimeter", Fmt.n2(p), "م", "m"),
                    Step("لكل متر مربع", "Per m²", "${Fmt.n2(p)} ÷ ${Fmt.n2(a)} = ${Fmt.n3(if (a > 0) p / a else 0.0)}", "م/م²", "m/m²"),
                    Step("قبل الهدر", "Before waste", Fmt.n2(p), "م", "m"),
                    wasteStep(p, "م", "m"),
                    Step("الشرايط", "Lengths", "${Fmt.n2(p * wf)} ÷ ${Fmt.n1(pl.angleM)} = ${cut(p * wf, pl.angleM)}", "شريط", "lengths")
                ),
                order = 8
            )
            val cdM2 = room.cdSpacingCm / 100.0
            val hgM = room.hangerSpacingCm / 100.0
            val points = if (cdM2 * hgM > 0) a / (cdM2 * hgM) else 0.0
            val pointSteps = listOf(
                areaStep(),
                Step("مساحة النقطة", "Area per point", "${Fmt.n2(cdM2)} × ${Fmt.n2(hgM)} = ${Fmt.n2(cdM2 * hgM)}", "م²", "m²"),
                Step("النقاط", "Points", "${Fmt.n2(a)} ÷ ${Fmt.n2(cdM2 * hgM)} = ${Fmt.n2(points)}", "نقطة", "points"),
                wasteStep(points, "قطعة", "pcs")
            )
            if (room.suspension == Suspension.JANSH) {
                add(
                    key = "jansh",
                    nameAr = "جنش",
                    nameEn = "Hanger clip (jansh)",
                    unitAr = "قطعة",
                    unitEn = "pcs",
                    raw = points,
                    pack = 1.0,
                    saleAr = "قطعة",
                    saleEn = "pc",
                    priceKey = MaterialKeys.JANSH,
                    steps = pointSteps + Step("جنش لكل نقطة", "One jansh per point", "${Fmt.n2(points)} × 1", "قطعة", "pcs"),
                    order = 9
                )
            } else {
                add(
                    key = "akmon",
                    nameAr = "أكمون",
                    nameEn = "Anchor (akmon)",
                    unitAr = "قطعة",
                    unitEn = "pcs",
                    raw = points,
                    pack = 1.0,
                    saleAr = "قطعة",
                    saleEn = "pc",
                    priceKey = MaterialKeys.AKMON,
                    steps = pointSteps + Step("أكمون لكل نقطة", "One anchor per point", "${Fmt.n2(points)} × 1", "قطعة", "pcs"),
                    order = 9
                )
                val tishM = points * (room.dropCm / 100.0)
                add(
                    key = "tish",
                    nameAr = "تيش",
                    nameEn = "Tie rod (tish)",
                    unitAr = "م",
                    unitEn = "m",
                    raw = tishM,
                    pack = pl.studM,
                    saleAr = "شريط ${Fmt.n1(pl.studM)} م",
                    saleEn = "${Fmt.n1(pl.studM)} m length",
                    priceKey = MaterialKeys.TISH,
                    steps = listOf(
                        Step("النقاط", "Points", Fmt.n2(points), "نقطة", "points"),
                        Step("السقوط", "Drop", Fmt.n2(room.dropCm / 100.0), "م", "m"),
                        Step("قبل الهدر", "Before waste", "${Fmt.n2(points)} × ${Fmt.n2(room.dropCm / 100.0)} = ${Fmt.n2(tishM)}", "م", "m"),
                        wasteStep(tishM, "م", "m"),
                        Step("الشرايط", "Lengths", "${Fmt.n2(tishM * wf)} ÷ ${Fmt.n1(pl.studM)} = ${cut(tishM * wf, pl.studM)}", "شريط", "lengths")
                    ),
                    order = 10
                )
                add(
                    key = "asfour",
                    nameAr = "عصفورة",
                    nameEn = "Clevis (asfour)",
                    unitAr = "قطعة",
                    unitEn = "pcs",
                    raw = points,
                    pack = 1.0,
                    saleAr = "قطعة",
                    saleEn = "pc",
                    priceKey = MaterialKeys.ASFOUR,
                    steps = pointSteps + Step("عصفورة لكل نقطة", "One clevis per point", "${Fmt.n2(points)} × 1", "قطعة", "pcs"),
                    order = 11
                )
                add(
                    key = "samoula",
                    nameAr = "صامولة",
                    nameEn = "Nut",
                    unitAr = "قطعة",
                    unitEn = "pcs",
                    raw = points * 2,
                    pack = 1.0,
                    saleAr = "قطعة",
                    saleEn = "pc",
                    priceKey = MaterialKeys.SAMOULA,
                    steps = pointSteps + Step("صامولتين لكل نقطة", "Two nuts per point", "${Fmt.n2(points)} × 2 = ${Fmt.n2(points * 2)}", "قطعة", "pcs"),
                    order = 12
                )
            }
        } else {
            val trackM = 2.0 * (spanCm(room) / 100.0 + depthCm(room) / 100.0)
            add(
                key = "track",
                nameAr = "ناعم U (تراك)",
                nameEn = "U track",
                unitAr = "م",
                unitEn = "m",
                raw = trackM,
                pack = pl.trackM,
                saleAr = "شريط ${Fmt.n1(pl.trackM)} م",
                saleEn = "${Fmt.n1(pl.trackM)} m length",
                priceKey = MaterialKeys.TRACK,
                steps = listOf(
                    Step("الطول", "Length", Fmt.n2(room.lengthCm / 100.0), "م", "m"),
                    Step("الارتفاع", "Height", Fmt.n2(room.heightCm / 100.0), "م", "m"),
                    Step("قبل الهدر", "Before waste", "2 × (${Fmt.n2(room.lengthCm / 100.0)} + ${Fmt.n2(room.heightCm / 100.0)}) = ${Fmt.n2(trackM)}", "م", "m"),
                    wasteStep(trackM, "م", "m"),
                    Step("الشرايط", "Lengths", "${Fmt.n2(trackM * wf)} ÷ ${Fmt.n1(pl.trackM)} = ${cut(trackM * wf, pl.trackM)}", "شريط", "lengths")
                ),
                order = 6
            )
            val studPerM2 = 1.0 / (room.studSpacingCm / 100.0)
            val studM = a * studPerM2
            add(
                key = "stud",
                nameAr = "خشن C (ستود)",
                nameEn = "C stud",
                unitAr = "م",
                unitEn = "m",
                raw = studM,
                pack = pl.studM,
                saleAr = "شريط ${Fmt.n1(pl.studM)} م",
                saleEn = "${Fmt.n1(pl.studM)} m length",
                priceKey = MaterialKeys.STUD,
                steps = listOf(
                    areaStep(),
                    Step("المسافة", "Spacing", Fmt.n2(room.studSpacingCm / 100.0), "م", "m"),
                    Step("لكل متر مربع", "Per m²", "1 ÷ ${Fmt.n2(room.studSpacingCm / 100.0)} = ${Fmt.n3(studPerM2)}", "م/م²", "m/m²"),
                    Step("قبل الهدر", "Before waste", "${Fmt.n2(a)} × ${Fmt.n3(studPerM2)} = ${Fmt.n2(studM)}", "م", "m"),
                    wasteStep(studM, "م", "m"),
                    Step("الشرايط", "Lengths", "${Fmt.n2(studM * wf)} ÷ ${Fmt.n1(pl.studM)} = ${cut(studM * wf, pl.studM)}", "شريط", "lengths")
                ),
                order = 7
            )
            add(
                key = "angle",
                nameAr = "زوي",
                nameEn = "Angle bead",
                unitAr = "م",
                unitEn = "m",
                raw = p,
                pack = pl.angleM,
                saleAr = "شريط ${Fmt.n1(pl.angleM)} م",
                saleEn = "${Fmt.n1(pl.angleM)} m length",
                priceKey = MaterialKeys.ANGLE,
                steps = listOf(
                    Step("المحيط", "Perimeter", Fmt.n2(p), "م", "m"),
                    Step("لكل متر مربع", "Per m²", "${Fmt.n2(p)} ÷ ${Fmt.n2(a)} = ${Fmt.n3(if (a > 0) p / a else 0.0)}", "م/م²", "m/m²"),
                    wasteStep(p, "م", "m"),
                    Step("الشرايط", "Lengths", "${Fmt.n2(p * wf)} ÷ ${Fmt.n1(pl.angleM)} = ${cut(p * wf, pl.angleM)}", "شريط", "lengths")
                ),
                order = 8
            )
        }

        // ---------- مسامير جبس ----------
        val gsRaw = a * 20.0 * layers * faces
        add(
            key = "gypsum_screw",
            nameAr = "مسامير جبس",
            nameEn = "Drywall screws",
            unitAr = "مسمار",
            unitEn = "screws",
            raw = gsRaw,
            pack = pk.gypsumScrewBox,
            saleAr = "علبة ${Fmt.egp(pk.gypsumScrewBox)}",
            saleEn = "box of ${Fmt.egp(pk.gypsumScrewBox)}",
            priceKey = MaterialKeys.GYPSUM_SCREW,
            steps = listOf(
                areaStep(),
                Step("لكل متر مربع", "Per m²", "20", "مسمار/م²", "screws/m²"),
                Step("قبل الهدر", "Before waste", "${Fmt.n2(a)} × 20 = ${Fmt.n2(gsRaw)}", "مسمار", "screws"),
                wasteStep(gsRaw, "مسمار", "screws"),
                Step("العلب", "Boxes", "${Fmt.n2(gsRaw * wf)} ÷ ${Fmt.egp(pk.gypsumScrewBox)} = ${pieces(gsRaw * wf, pk.gypsumScrewBox)}", "علبة", "boxes")
            ),
            order = 13
        )

        // ---------- مسامير تيك ----------
        val runs = if (room.type.isCeiling) max(1, ceil(depthCm(room) / room.omegaSpacingCm.toDouble()).toInt()) else 0
        val studs = if (room.type.isCeiling) 0 else max(1, (Math.floor(spanCm(room) / room.studSpacingCm.toDouble()) + 1).toInt())
        val tekRaw = (runs * 14 + studs * 4).toDouble()
        val tekSteps = if (room.type.isCeiling) listOf(
            Step("خطوط الأوميجا", "Omega runs", "$runs", "خط", "runs"),
            Step("لكل خط", "Per run", "14", "مسمار", "screws"),
            Step("قبل الهدر", "Before waste", "$runs × 14 = ${Fmt.n2(tekRaw)}", "مسمار", "screws"),
            wasteStep(tekRaw, "مسمار", "screws"),
            Step("العلب", "Boxes", "${Fmt.n2(tekRaw * wf)} ÷ ${Fmt.egp(pk.tekScrewBox)} = ${pieces(tekRaw * wf, pk.tekScrewBox)}", "علبة", "boxes")
        ) else listOf(
            Step("عدد الستود", "Studs", "$studs", "ستود", "studs"),
            Step("لكل ستود", "Per stud", "4", "مسمار", "screws"),
            Step("قبل الهدر", "Before waste", "$studs × 4 = ${Fmt.n2(tekRaw)}", "مسمار", "screws"),
            wasteStep(tekRaw, "مسمار", "screws"),
            Step("العلب", "Boxes", "${Fmt.n2(tekRaw * wf)} ÷ ${Fmt.egp(pk.tekScrewBox)} = ${pieces(tekRaw * wf, pk.tekScrewBox)}", "علبة", "boxes")
        )
        add(
            key = "tek_screw",
            nameAr = "مسامير تيك",
            nameEn = "Self-tapping screws",
            unitAr = "مسمار",
            unitEn = "screws",
            raw = tekRaw,
            pack = pk.tekScrewBox,
            saleAr = "علبة ${Fmt.egp(pk.tekScrewBox)}",
            saleEn = "box of ${Fmt.egp(pk.tekScrewBox)}",
            priceKey = MaterialKeys.TEK_SCREW,
            steps = tekSteps,
            order = 14
        )

        // ---------- شاش ----------
        val tapeRaw = a * 1.4 * faces
        add(
            key = "tape",
            nameAr = "شاش (شريط)",
            nameEn = "Joint tape",
            unitAr = "م",
            unitEn = "m",
            raw = tapeRaw,
            pack = pk.tapeRollM,
            saleAr = "لفة ${Fmt.egp(pk.tapeRollM)} م",
            saleEn = "roll of ${Fmt.egp(pk.tapeRollM)} m",
            priceKey = MaterialKeys.TAPE,
            steps = listOf(
                areaStep(),
                Step("لكل متر مربع", "Per m²", "1.4", "م/م²", "m/m²"),
                Step("قبل الهدر", "Before waste", "${Fmt.n2(a)} × 1.4 = ${Fmt.n2(tapeRaw)}", "م", "m"),
                wasteStep(tapeRaw, "م", "m"),
                Step("اللفات", "Rolls", "${Fmt.n2(tapeRaw * wf)} ÷ ${Fmt.egp(pk.tapeRollM)} = ${pieces(tapeRaw * wf, pk.tapeRollM)}", "لفة", "rolls")
            ),
            order = 15
        )

        // ---------- معجون ----------
        val compRaw = a * 0.5 * faces
        add(
            key = "compound",
            nameAr = "معجون",
            nameEn = "Joint compound",
            unitAr = "كجم",
            unitEn = "kg",
            raw = compRaw,
            pack = pk.compoundBagKg,
            saleAr = "شيكارة ${Fmt.egp(pk.compoundBagKg)} كجم",
            saleEn = "bag of ${Fmt.egp(pk.compoundBagKg)} kg",
            priceKey = MaterialKeys.COMPOUND,
            steps = listOf(
                areaStep(),
                Step("لكل متر مربع", "Per m²", "0.5", "كجم/م²", "kg/m²"),
                Step("قبل الهدر", "Before waste", "${Fmt.n2(a)} × 0.5 = ${Fmt.n2(compRaw)}", "كجم", "kg"),
                wasteStep(compRaw, "كجم", "kg"),
                Step("الشكاير", "Bags", "${Fmt.n2(compRaw * wf)} ÷ ${Fmt.egp(pk.compoundBagKg)} = ${pieces(compRaw * wf, pk.compoundBagKg)}", "شيكارة", "bags")
            ),
            order = 16
        )

        // ---------- صوف عزل ----------
        if (room.type == WorkType.PARTITION) {
            add(
                key = "insulation",
                nameAr = "صوف عزل",
                nameEn = "Mineral wool",
                unitAr = "م²",
                unitEn = "m²",
                raw = a,
                pack = pk.insulationRollM2,
                saleAr = "لفة ${Fmt.egp(pk.insulationRollM2)} م²",
                saleEn = "roll of ${Fmt.egp(pk.insulationRollM2)} m²",
                priceKey = MaterialKeys.INSULATION,
                steps = listOf(
                    areaStep(),
                    Step("لكل متر مربع", "Per m²", "1.0", "م²/م²", "m²/m²"),
                    Step("قبل الهدر", "Before waste", Fmt.n2(a), "م²", "m²"),
                    wasteStep(a, "م²", "m²"),
                    Step("اللفات", "Rolls", "${Fmt.n2(a * wf)} ÷ ${Fmt.egp(pk.insulationRollM2)} = ${pieces(a * wf, pk.insulationRollM2)}", "لفة", "rolls")
                ),
                order = 17
            )
        }

        val pointsOut = if (room.type.isCeiling) {
            val cdM2 = room.cdSpacingCm / 100.0
            val hgM = room.hangerSpacingCm / 100.0
            if (cdM2 * hgM > 0) a / (cdM2 * hgM) else 0.0
        } else 0.0

        return Takeoff(
            areaM2 = a,
            perimeterM = p,
            lines = lines.sortedBy { it.order },
            wastePercent = room.wastePercent,
            workType = room.type,
            faces = faces,
            layers = layers,
            hangerPoints = pointsOut,
            omegaSpacingCm = room.omegaSpacingCm,
            cdSpacingCm = room.cdSpacingCm
        )
    }

    /**
     * Sums the exact quantities of every room first, then rounds once into sale units.
     * Never round per room: that is how a crew ends up buying two extra boxes.
     */
    fun aggregate(takeoffs: List<Takeoff>): List<TakeoffLine> {
        if (takeoffs.isEmpty()) return emptyList()
        val byKey = LinkedHashMap<String, MutableList<TakeoffLine>>()
        takeoffs.forEach { t -> t.lines.forEach { l -> byKey.getOrPut(l.key) { mutableListOf() }.add(l) } }
        val out = mutableListOf<TakeoffLine>()
        byKey.forEach { (_, group) ->
            val first = group.first()
            val rawSum = group.sumOf { it.rawExact }
            val exactSum = group.sumOf { it.exact }
            out += first.copy(
                rawExact = rawSum,
                exact = exactSum,
                salePieces = pieces(exactSum, first.packSize)
            )
        }
        return out.sortedBy { it.order }
    }
}
