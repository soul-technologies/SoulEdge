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
    /** How much of the unit one sale unit holds: 1 piece, 3 m, 1000 screws, 50 m, 25 kg. */
    val packSize: Double,
    val salePieces: Int,
    val priceKey: String,
    val formulaAr: String,
    val formulaEn: String,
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

    /** Area in m², openings already subtracted. */
    fun area(room: Room): Double {
        val outline = room.outline
        val gross = if (outline != null && outline.size >= 3) {
            polyAreaM2(outline)
        } else {
            val l = room.lengthCm / 100.0
            val other = if (room.type.isCeiling) room.widthCm / 100.0 else room.heightCm / 100.0
            l * other
        }
        val openings = room.openings.sumOf { it.areaM2 }
        return max(0.0, gross - openings)
    }

    /** Perimeter in m, from the same outline the area came from. */
    fun perimeter(room: Room): Double {
        val outline = room.outline
        if (outline != null && outline.size >= 3) return polyPerimeterM(outline)
        val l = room.lengthCm / 100.0
        val other = if (room.type.isCeiling) room.widthCm / 100.0 else room.heightCm / 100.0
        return 2.0 * (l + other)
    }

    /** The run length the profiles span, used for the screw counts and the plan drawing. */
    fun runLengthCm(room: Room): Double = room.lengthCm.toDouble()
    fun spanCm(room: Room): Double = if (room.type.isCeiling) room.widthCm.toDouble() else room.heightCm.toDouble()

    private fun pieces(exact: Double, pack: Double): Int =
        if (pack <= 0.0) 0 else ceil(exact / pack - 1e-9).toInt()

    private fun cut(totalMetres: Double, lengthM: Double): Int =
        if (lengthM <= 0.0) 0 else ceil(totalMetres / lengthM - 1e-9).toInt()

    fun takeoff(room: Room): Takeoff {
        val a = area(room)
        val p = perimeter(room)
        val waste = room.wastePercent / 100.0
        val wf = 1.0 + waste
        val faces = room.faces
        val layers = room.layers
        val pl = room.profileLengths
        val pk = room.packs
        val lines = mutableListOf<TakeoffLine>()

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
            formulaAr: String,
            formulaEn: String,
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
                formulaAr = formulaAr,
                formulaEn = formulaEn,
                ownNumberAr = ownAr,
                ownNumberEn = ownEn,
                order = order
            )
        }

        // ---------- ألواح ----------
        val bpm = room.boardSize.boardsPerM2
        val boardsRaw = a * bpm * layers * faces
        val boardAr = mutableListOf<String>()
        boardAr += "${Fmt.n2(a)} م² × ${Fmt.n3(bpm)} لوح/م²"
        if (layers > 1) boardAr += "× $layers طبقة"
        if (faces > 1) boardAr += "× $faces وش"
        boardAr += "= ${Fmt.n2(boardsRaw)} لوح"
        boardAr += "+ هدر ${room.wastePercent}% = ${Fmt.n2(boardsRaw * wf)} لوح"
        boardAr += "→ ${pieces(boardsRaw * wf, 1.0)} لوح"
        val boardEn = mutableListOf<String>()
        boardEn += "${Fmt.n2(a)} m² × ${Fmt.n3(bpm)} boards/m²"
        if (layers > 1) boardEn += "× $layers layer"
        if (faces > 1) boardEn += "× $faces faces"
        boardEn += "= ${Fmt.n2(boardsRaw)} boards"
        boardEn += "+ ${room.wastePercent}% waste = ${Fmt.n2(boardsRaw * wf)}"
        boardEn += "→ ${pieces(boardsRaw * wf, 1.0)} boards"
        add(
            key = "boards",
            nameAr = "ألواح ${room.boardSize.wCm}×${room.boardSize.hCm}",
            nameEn = "Boards ${room.boardSize.wCm}×${room.boardSize.hCm}",
            unitAr = "لوح", unitEn = "boards",
            raw = boardsRaw, pack = 1.0,
            saleAr = "لوح", saleEn = "board",
            priceKey = MaterialKeys.boardKey(room.boardThicknessMm),
            formulaAr = boardAr.joinToString(" "),
            formulaEn = boardEn.joinToString(" "),
            order = 1
        )

        // ---------- بيت نور: وش البطن ----------
        if (room.type == WorkType.LIGHT_COVE) {
            val bandW = room.coveBandCm / 100.0
            val bandRaw = p * bandW
            add(
                key = "band_boards",
                nameAr = "ألواح وش البطن",
                nameEn = "Cove band boards",
                unitAr = "لوح", unitEn = "boards",
                raw = bandRaw / room.boardSize.areaM2,
                pack = 1.0,
                saleAr = "لوح", saleEn = "board",
                priceKey = MaterialKeys.boardKey(room.boardThicknessMm),
                formulaAr = "المحيط ${Fmt.n2(p)} م × عرض البطن ${Fmt.n2(bandW)} م = ${Fmt.n2(bandRaw)} م² ÷ ${Fmt.n2(room.boardSize.areaM2)} م² للوح = ${Fmt.n2(bandRaw / room.boardSize.areaM2)} لوح، + هدر ${room.wastePercent}%",
                formulaEn = "Perimeter ${Fmt.n2(p)} m × band width ${Fmt.n2(bandW)} m = ${Fmt.n2(bandRaw)} m² ÷ ${Fmt.n2(room.boardSize.areaM2)} m² per board",
                ownAr = "عرض البطن رقمك أنت",
                ownEn = "Band width is your number",
                order = 2
            )
            val batRaw = p * room.bataniaPerM
            add(
                key = "batania",
                nameAr = "بطنية",
                nameEn = "Cove frame (batania)",
                unitAr = "قطعة", unitEn = "pcs",
                raw = batRaw, pack = 1.0,
                saleAr = "قطعة", saleEn = "pc",
                priceKey = MaterialKeys.BATANIA,
                formulaAr = "المحيط ${Fmt.n2(p)} م × ${Fmt.n3(room.bataniaPerM)} قطعة/م = ${Fmt.n2(batRaw)} قطعة",
                formulaEn = "Perimeter ${Fmt.n2(p)} m × ${Fmt.n3(room.bataniaPerM)} pcs/m = ${Fmt.n2(batRaw)} pcs",
                ownAr = "البحث ملقاش معامل للبطنية، فده رقمك أنت (قطعة لكل متر)",
                ownEn = "No coefficient exists for the cove frame, so this is your number",
                order = 3
            )
        }

        if (room.type.isCeiling) {
            // ---------- أوميجا ----------
            val omPerM2 = 1.0 / (room.omegaSpacingCm / 100.0)
            val omM = a * omPerM2
            add(
                key = "omega",
                nameAr = "أوميجا",
                nameEn = "Omega",
                unitAr = "م", unitEn = "m",
                raw = omM, pack = pl.omegaM,
                saleAr = "شريط ${Fmt.n1(pl.omegaM)} م", saleEn = "${Fmt.n1(pl.omegaM)} m length",
                priceKey = MaterialKeys.OMEGA,
                formulaAr = "المساحة ${Fmt.n2(a)} م² × ${Fmt.n3(omPerM2)} م/م² (1 ÷ ${Fmt.n2(room.omegaSpacingCm / 100.0)} م) = ${Fmt.n2(omM)} م، + هدر ${room.wastePercent}% = ${Fmt.n2(omM * wf)} م ÷ ${Fmt.n1(pl.omegaM)} م = ${cut(omM * wf, pl.omegaM)} شريط",
                formulaEn = "Area ${Fmt.n2(a)} m² × ${Fmt.n3(omPerM2)} m/m² (1 ÷ ${Fmt.n2(room.omegaSpacingCm / 100.0)} m) = ${Fmt.n2(omM)} m ÷ ${Fmt.n1(pl.omegaM)} m = ${cut(omM * wf, pl.omegaM)} lengths",
                order = 4
            )
            // ---------- سي ----------
            val cdPerM2 = 1.0 / (room.cdSpacingCm / 100.0)
            val cdM = a * cdPerM2
            add(
                key = "cd",
                nameAr = "سي CD",
                nameEn = "CD profile",
                unitAr = "م", unitEn = "m",
                raw = cdM, pack = pl.cdM,
                saleAr = "شريط ${Fmt.n1(pl.cdM)} م", saleEn = "${Fmt.n1(pl.cdM)} m length",
                priceKey = MaterialKeys.CD,
                formulaAr = "المساحة ${Fmt.n2(a)} م² × ${Fmt.n3(cdPerM2)} م/م² (1 ÷ ${Fmt.n2(room.cdSpacingCm / 100.0)} م) = ${Fmt.n2(cdM)} م، + هدر = ${Fmt.n2(cdM * wf)} م ÷ ${Fmt.n1(pl.cdM)} م = ${cut(cdM * wf, pl.cdM)} شريط",
                formulaEn = "Area ${Fmt.n2(a)} m² × ${Fmt.n3(cdPerM2)} m/m² = ${Fmt.n2(cdM)} m ÷ ${Fmt.n1(pl.cdM)} m = ${cut(cdM * wf, pl.cdM)} lengths",
                order = 5
            )
            // ---------- زوي ----------
            add(
                key = "angle",
                nameAr = "زوي",
                nameEn = "Angle bead",
                unitAr = "م", unitEn = "m",
                raw = p, pack = pl.angleM,
                saleAr = "شريط ${Fmt.n1(pl.angleM)} م", saleEn = "${Fmt.n1(pl.angleM)} m length",
                priceKey = MaterialKeys.ANGLE,
                formulaAr = "المحيط ${Fmt.n2(p)} م ÷ المساحة ${Fmt.n2(a)} م² = ${Fmt.n3(if (a > 0) p / a else 0.0)} م/م²، والإجمالي ${Fmt.n2(p)} م، + هدر = ${Fmt.n2(p * wf)} م ÷ ${Fmt.n1(pl.angleM)} م = ${cut(p * wf, pl.angleM)} شريط",
                formulaEn = "Perimeter ${Fmt.n2(p)} m ÷ area ${Fmt.n2(a)} m² = ${Fmt.n3(if (a > 0) p / a else 0.0)} m/m², total ${Fmt.n2(p)} m ÷ ${Fmt.n1(pl.angleM)} m = ${cut(p * wf, pl.angleM)} lengths",
                order = 8
            )
            // ---------- نقاط التعليق ----------
            val cdM2 = room.cdSpacingCm / 100.0
            val hgM = room.hangerSpacingCm / 100.0
            val points = if (cdM2 * hgM > 0) a / (cdM2 * hgM) else 0.0
            val pointsExact = points * wf
            if (room.suspension == Suspension.JANSH) {
                add(
                    key = "jansh",
                    nameAr = "جنش",
                    nameEn = "Hanger clip (jansh)",
                    unitAr = "قطعة", unitEn = "pcs",
                    raw = points, pack = 1.0,
                    saleAr = "قطعة", saleEn = "pc",
                    priceKey = MaterialKeys.JANSH,
                    formulaAr = "المساحة ${Fmt.n2(a)} م² ÷ (${Fmt.n2(cdM2)} م سي × ${Fmt.n2(hgM)} م تعليق) = ${Fmt.n2(points)} نقطة، + هدر = ${Fmt.n2(pointsExact)} قطعة. كل نقطة = جنش واحد",
                    formulaEn = "Area ${Fmt.n2(a)} m² ÷ (${Fmt.n2(cdM2)} m CD × ${Fmt.n2(hgM)} m hanger) = ${Fmt.n2(points)} points; one jansh per point",
                    order = 9
                )
            } else {
                add(
                    key = "akmon",
                    nameAr = "أكمون",
                    nameEn = "Anchor (akmon)",
                    unitAr = "قطعة", unitEn = "pcs",
                    raw = points, pack = 1.0,
                    saleAr = "قطعة", saleEn = "pc",
                    priceKey = MaterialKeys.AKMON,
                    formulaAr = "${Fmt.n2(points)} نقطة × 1 أكمون = ${Fmt.n2(pointsExact)} قطعة",
                    formulaEn = "${Fmt.n2(points)} points × 1 anchor each",
                    order = 9
                )
                val tishM = points * (room.dropCm / 100.0)
                add(
                    key = "tish",
                    nameAr = "تيش",
                    nameEn = "Tie rod (tish)",
                    unitAr = "م", unitEn = "m",
                    raw = tishM, pack = pl.studM,
                    saleAr = "شريط ${Fmt.n1(pl.studM)} م", saleEn = "${Fmt.n1(pl.studM)} m length",
                    priceKey = MaterialKeys.TISH,
                    formulaAr = "${Fmt.n2(points)} نقطة × سقوط ${Fmt.n2(room.dropCm / 100.0)} م = ${Fmt.n2(tishM)} م تيش، + هدر = ${Fmt.n2(tishM * wf)} م ÷ ${Fmt.n1(pl.studM)} م = ${cut(tishM * wf, pl.studM)} شريط",
                    formulaEn = "${Fmt.n2(points)} points × drop ${Fmt.n2(room.dropCm / 100.0)} m = ${Fmt.n2(tishM)} m",
                    order = 10
                )
                add(
                    key = "asfour",
                    nameAr = "عصفورة",
                    nameEn = "Clevis (asfour)",
                    unitAr = "قطعة", unitEn = "pcs",
                    raw = points, pack = 1.0,
                    saleAr = "قطعة", saleEn = "pc",
                    priceKey = MaterialKeys.ASFOUR,
                    formulaAr = "${Fmt.n2(points)} نقطة × 1 عصفورة = ${Fmt.n2(pointsExact)} قطعة",
                    formulaEn = "${Fmt.n2(points)} points × 1 clevis",
                    order = 11
                )
                add(
                    key = "samoula",
                    nameAr = "صامولة",
                    nameEn = "Nut",
                    unitAr = "قطعة", unitEn = "pcs",
                    raw = points * 2, pack = 1.0,
                    saleAr = "قطعة", saleEn = "pc",
                    priceKey = MaterialKeys.SAMOULA,
                    formulaAr = "${Fmt.n2(points)} نقطة × 2 صامولة = ${Fmt.n2(points * 2)} قطعة",
                    formulaEn = "${Fmt.n2(points)} points × 2 nuts",
                    order = 12
                )
            }
        } else {
            // ---------- ناعم U ----------
            val trackM = 2.0 * (room.lengthCm / 100.0 + room.heightCm / 100.0)
            add(
                key = "track",
                nameAr = "ناعم U (تراك)",
                nameEn = "U track",
                unitAr = "م", unitEn = "m",
                raw = trackM, pack = pl.trackM,
                saleAr = "شريط ${Fmt.n1(pl.trackM)} م", saleEn = "${Fmt.n1(pl.trackM)} m length",
                priceKey = MaterialKeys.TRACK,
                formulaAr = "2 × (الطول ${Fmt.n2(room.lengthCm / 100.0)} م + الارتفاع ${Fmt.n2(room.heightCm / 100.0)} م) = ${Fmt.n2(trackM)} م، + هدر = ${Fmt.n2(trackM * wf)} م ÷ ${Fmt.n1(pl.trackM)} م = ${cut(trackM * wf, pl.trackM)} شريط",
                formulaEn = "2 × (length + height) = ${Fmt.n2(trackM)} m ÷ ${Fmt.n1(pl.trackM)} m = ${cut(trackM * wf, pl.trackM)} lengths",
                order = 6
            )
            // ---------- خشن C ----------
            val studPerM2 = 1.0 / (room.studSpacingCm / 100.0)
            val studM = a * studPerM2
            add(
                key = "stud",
                nameAr = "خشن C (ستود)",
                nameEn = "C stud",
                unitAr = "م", unitEn = "m",
                raw = studM, pack = pl.studM,
                saleAr = "شريط ${Fmt.n1(pl.studM)} م", saleEn = "${Fmt.n1(pl.studM)} m length",
                priceKey = MaterialKeys.STUD,
                formulaAr = "المساحة ${Fmt.n2(a)} م² × ${Fmt.n3(studPerM2)} م/م² (1 ÷ ${Fmt.n2(room.studSpacingCm / 100.0)} م) = ${Fmt.n2(studM)} م، + هدر = ${Fmt.n2(studM * wf)} م ÷ ${Fmt.n1(pl.studM)} م = ${cut(studM * wf, pl.studM)} شريط",
                formulaEn = "Area ${Fmt.n2(a)} m² × ${Fmt.n3(studPerM2)} m/m² = ${Fmt.n2(studM)} m ÷ ${Fmt.n1(pl.studM)} m = ${cut(studM * wf, pl.studM)} lengths",
                order = 7
            )
            // ---------- زوي ----------
            add(
                key = "angle",
                nameAr = "زوي",
                nameEn = "Angle bead",
                unitAr = "م", unitEn = "m",
                raw = p, pack = pl.angleM,
                saleAr = "شريط ${Fmt.n1(pl.angleM)} م", saleEn = "${Fmt.n1(pl.angleM)} m length",
                priceKey = MaterialKeys.ANGLE,
                formulaAr = "المحيط ${Fmt.n2(p)} م ÷ المساحة ${Fmt.n2(a)} م² = ${Fmt.n3(if (a > 0) p / a else 0.0)} م/م²، والإجمالي ${Fmt.n2(p)} م، + هدر = ${Fmt.n2(p * wf)} م ÷ ${Fmt.n1(pl.angleM)} م = ${cut(p * wf, pl.angleM)} شريط",
                formulaEn = "Perimeter ${Fmt.n2(p)} m ÷ area ${Fmt.n2(a)} m² = ${Fmt.n3(if (a > 0) p / a else 0.0)} m/m², total ${Fmt.n2(p)} m ÷ ${Fmt.n1(pl.angleM)} m = ${cut(p * wf, pl.angleM)} lengths",
                order = 8
            )
        }

        // ---------- مسامير جبس ----------
        val gsRaw = a * 20.0 * layers * faces
        add(
            key = "gypsum_screw",
            nameAr = "مسامير جبس",
            nameEn = "Drywall screws",
            unitAr = "مسمار", unitEn = "screws",
            raw = gsRaw, pack = pk.gypsumScrewBox,
            saleAr = "علبة ${Fmt.egp(pk.gypsumScrewBox)}", saleEn = "box of ${Fmt.egp(pk.gypsumScrewBox)}",
            priceKey = MaterialKeys.GYPSUM_SCREW,
            formulaAr = "المساحة ${Fmt.n2(a)} م² × 20 مسمار/م²" + (if (layers > 1 || faces > 1) " × $layers طبقة × $faces وش" else "") + " = ${Fmt.n2(gsRaw)} مسمار، + هدر = ${Fmt.n2(gsRaw * wf)} ÷ ${Fmt.egp(pk.gypsumScrewBox)} = ${pieces(gsRaw * wf, pk.gypsumScrewBox)} علبة",
            formulaEn = "Area ${Fmt.n2(a)} m² × 20 screws/m² = ${Fmt.n2(gsRaw)} screws ÷ ${Fmt.egp(pk.gypsumScrewBox)} = ${pieces(gsRaw * wf, pk.gypsumScrewBox)} boxes",
            order = 13
        )

        // ---------- مسامير تيك ----------
        val runs: Int
        val studs: Int
        if (room.type.isCeiling) {
            runs = max(1, ceil(spanCm(room) / room.omegaSpacingCm.toDouble()).toInt())
            studs = 0
        } else {
            runs = 0
            studs = max(1, (Math.floor(room.lengthCm / room.studSpacingCm.toDouble()) + 1).toInt())
        }
        val tekRaw = (runs * 14 + studs * 4).toDouble()
        add(
            key = "tek_screw",
            nameAr = "مسامير تيك",
            nameEn = "Self-tapping screws",
            unitAr = "مسمار", unitEn = "screws",
            raw = tekRaw, pack = pk.tekScrewBox,
            saleAr = "علبة ${Fmt.egp(pk.tekScrewBox)}", saleEn = "box of ${Fmt.egp(pk.tekScrewBox)}",
            priceKey = MaterialKeys.TEK_SCREW,
            formulaAr = if (room.type.isCeiling)
                "$runs خط أوميجا × 14 مسمار = ${Fmt.n2(tekRaw)} مسمار، + هدر = ${Fmt.n2(tekRaw * wf)} ÷ ${Fmt.egp(pk.tekScrewBox)} = ${pieces(tekRaw * wf, pk.tekScrewBox)} علبة"
            else
                "$studs ستود × 4 مسامير = ${Fmt.n2(tekRaw)} مسمار، + هدر = ${Fmt.n2(tekRaw * wf)} ÷ ${Fmt.egp(pk.tekScrewBox)} = ${pieces(tekRaw * wf, pk.tekScrewBox)} علبة",
            formulaEn = if (room.type.isCeiling)
                "$runs omega runs × 14 screws = ${Fmt.n2(tekRaw)} screws"
            else
                "$studs studs × 4 screws = ${Fmt.n2(tekRaw)} screws",
            order = 14
        )

        // ---------- شاش ----------
        val tapeRaw = a * 1.4 * faces
        add(
            key = "tape",
            nameAr = "شاش (شريط)",
            nameEn = "Joint tape",
            unitAr = "م", unitEn = "m",
            raw = tapeRaw, pack = pk.tapeRollM,
            saleAr = "لفة ${Fmt.egp(pk.tapeRollM)} م", saleEn = "roll of ${Fmt.egp(pk.tapeRollM)} m",
            priceKey = MaterialKeys.TAPE,
            formulaAr = "المساحة ${Fmt.n2(a)} م² × 1.4 م/م²" + (if (faces > 1) " × $faces وش" else "") + " = ${Fmt.n2(tapeRaw)} م، + هدر = ${Fmt.n2(tapeRaw * wf)} ÷ ${Fmt.egp(pk.tapeRollM)} = ${pieces(tapeRaw * wf, pk.tapeRollM)} لفة",
            formulaEn = "Area ${Fmt.n2(a)} m² × 1.4 m/m² = ${Fmt.n2(tapeRaw)} m ÷ ${Fmt.egp(pk.tapeRollM)} m = ${pieces(tapeRaw * wf, pk.tapeRollM)} rolls",
            order = 15
        )

        // ---------- معجون ----------
        val compRaw = a * 0.5 * faces
        add(
            key = "compound",
            nameAr = "معجون",
            nameEn = "Joint compound",
            unitAr = "كجم", unitEn = "kg",
            raw = compRaw, pack = pk.compoundBagKg,
            saleAr = "شيكارة ${Fmt.egp(pk.compoundBagKg)} كجم", saleEn = "bag of ${Fmt.egp(pk.compoundBagKg)} kg",
            priceKey = MaterialKeys.COMPOUND,
            formulaAr = "المساحة ${Fmt.n2(a)} م² × 0.5 كجم/م²" + (if (faces > 1) " × $faces وش" else "") + " = ${Fmt.n2(compRaw)} كجم، + هدر = ${Fmt.n2(compRaw * wf)} ÷ ${Fmt.egp(pk.compoundBagKg)} = ${pieces(compRaw * wf, pk.compoundBagKg)} شيكارة",
            formulaEn = "Area ${Fmt.n2(a)} m² × 0.5 kg/m² = ${Fmt.n2(compRaw)} kg ÷ ${Fmt.egp(pk.compoundBagKg)} kg = ${pieces(compRaw * wf, pk.compoundBagKg)} bags",
            order = 16
        )

        // ---------- صوف عزل ----------
        if (room.type == WorkType.PARTITION) {
            add(
                key = "insulation",
                nameAr = "صوف عزل",
                nameEn = "Mineral wool",
                unitAr = "م²", unitEn = "m²",
                raw = a, pack = pk.insulationRollM2,
                saleAr = "لفة ${Fmt.egp(pk.insulationRollM2)} م²", saleEn = "roll of ${Fmt.egp(pk.insulationRollM2)} m²",
                priceKey = MaterialKeys.INSULATION,
                formulaAr = "المساحة ${Fmt.n2(a)} م² × 1.0 م²/م² = ${Fmt.n2(a)} م²، + هدر = ${Fmt.n2(a * wf)} ÷ ${Fmt.egp(pk.insulationRollM2)} = ${pieces(a * wf, pk.insulationRollM2)} لفة",
                formulaEn = "Area ${Fmt.n2(a)} m² × 1.0 m²/m² = ${Fmt.n2(a)} m² ÷ ${Fmt.egp(pk.insulationRollM2)} = ${pieces(a * wf, pk.insulationRollM2)} rolls",
                order = 17
            )
        }

        val points = if (room.type.isCeiling) {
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
            hangerPoints = points,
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
