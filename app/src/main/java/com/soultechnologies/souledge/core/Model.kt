package com.soultechnologies.souledge.core

/** The four kinds of work a gypsum board crew quotes. */
enum class WorkType {
    FLAT_CEILING,   // سقف فلات
    LIGHT_COVE,     // بيت نور
    LINING_WALL,    // حيطة تبطين
    PARTITION,      // قاطع
    CURVE;          // منحني / ديكور

    val faces: Int get() = if (this == PARTITION) 2 else 1
    val isCeiling: Boolean get() = this == FLAT_CEILING || this == LIGHT_COVE || this == CURVE
}

/** Board sizes sold in Egypt. 120x300 is the Knauf board, 120x240 the local one. */
enum class BoardSize(val wCm: Int, val hCm: Int) {
    B120x240(120, 240),
    B120x300(120, 300);

    val areaM2: Double get() = (wCm / 100.0) * (hCm / 100.0)
    val boardsPerM2: Double get() = 1.0 / areaM2
}

/** How each hanger point is built. They are different parts, not synonyms. */
enum class Suspension { JANSH, TISH_SET }

data class Pt(val xCm: Double, val yCm: Double)

data class Opening(
    val id: String,
    val widthCm: Int,
    val heightCm: Int,
    val count: Int = 1,
    val door: Boolean = true
) {
    val areaM2: Double get() = (widthCm / 100.0) * (heightCm / 100.0) * count
}

/** Sale lengths of the steel profiles, editable because Knauf Egypt sells 4 m as well as 3 m. */
data class ProfileLengths(
    val omegaM: Double = 3.0,
    val cdM: Double = 3.0,
    val angleM: Double = 3.0,
    val trackM: Double = 3.0,
    val studM: Double = 3.0
)

/** Pack sizes that differ by brand. Editable in الأسعار, marked as the user's own numbers. */
data class Packs(
    val gypsumScrewBox: Double = 1000.0,
    val tekScrewBox: Double = 500.0,
    val tapeRollM: Double = 50.0,
    val compoundBagKg: Double = 25.0,
    val insulationRollM2: Double = 10.0
)

data class Room(
    val id: String = "room-1",
    val name: String = "",
    val type: WorkType = WorkType.FLAT_CEILING,
    val lengthCm: Int = 400,
    val widthCm: Int = 500,
    val heightCm: Int = 300,
    val dropCm: Int = 15,
    val boardSize: BoardSize = BoardSize.B120x300,
    val boardThicknessMm: Double = 12.5,
    val omegaSpacingCm: Int = 50,
    val cdSpacingCm: Int = 100,
    val studSpacingCm: Int = 60,
    val hangerSpacingCm: Int = 80,
    val suspension: Suspension = Suspension.JANSH,
    val wastePercent: Int = 10,
    val layers: Int = 1,
    val openings: List<Opening> = emptyList(),
    val profileLengths: ProfileLengths = ProfileLengths(),
    val packs: Packs = Packs(),
    /** When the room was drawn with a finger this holds the snapped outline in centimetres. */
    val outline: List<Pt>? = null,
    /** Light cove: width of the dropped band around the perimeter. */
    val coveBandCm: Int = 30,
    /** Light cove: بطنية pieces per linear metre. The research found no coefficient, so this is the user's number. */
    val bataniaPerM: Double = 1.0,
    /** A curved run: the length along the arc, when he measures it, instead of the chord. */
    val arcLengthCm: Int = 0,
    /** Where this shape sits on the project plan, top left corner in cm. The editor moves it. */
    val xCm: Int = 0,
    val yCm: Int = 0,
    /** The shape this one sits inside, if any. A light cove inside a flat ceiling. */
    val parentId: String? = null,
    /**
     * His switch: true means this shape's area comes off the shape around it,
     * false means it is counted on its own. Default is the deducted reading,
     * because a cove inside a ceiling means fewer flat boards there.
     */
    val deductFromParent: Boolean = true
) {
    val faces: Int get() = type.faces

    companion object {
        /** Default waste per work type, from the market research. */
        fun defaultWaste(type: WorkType): Int = when (type) {
            WorkType.FLAT_CEILING -> 10
            WorkType.LINING_WALL -> 10
            WorkType.PARTITION -> 10
            WorkType.LIGHT_COVE -> 15
            WorkType.CURVE -> 20
        }
    }
}

/** Prices the contractor types once. Keyed by material key. */
data class Prices(
    val map: Map<String, Double> = emptyMap(),
    val marginPercent: Int = 25,
    /** True while the list is still the starter list, so the screen can say so. */
    val starter: Boolean = false
) {
    fun price(key: String): Double = map[key] ?: 0.0
    fun has(key: String): Boolean = (map[key] ?: 0.0) > 0.0
    fun with(key: String, value: Double): Prices = copy(map = map + (key to value))
}

object MaterialKeys {
    const val BOARD_95 = "board_9_5"
    const val BOARD_125 = "board_12_5"
    const val OMEGA = "omega"
    const val CD = "cd"
    const val ANGLE = "angle"
    const val TRACK = "track"
    const val STUD = "stud"
    const val JANSH = "jansh"
    const val AKMON = "akmon"
    const val TISH = "tish"
    const val ASFOUR = "asfour"
    const val SAMOULA = "samoula"
    const val GYPSUM_SCREW = "gypsum_screw"
    const val TEK_SCREW = "tek_screw"
    const val TAPE = "tape"
    const val COMPOUND = "compound"
    const val INSULATION = "insulation"
    const val BATANIA = "batania"

    fun boardKey(thicknessMm: Double): String = if (thicknessMm <= 10.0) BOARD_95 else BOARD_125
}
