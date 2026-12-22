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

/**
 * The geometry a shape can have. Every kind is his: the numbers below are the ones
 * he types, and the outline is generated from them so nothing downstream changes.
 */
enum class ShapeKind { RECT, CIRCLE, TRIANGLE, POLY, STEPPED, ARC }

/** How each hanger point is built. They are different parts, not synonyms. */
enum class Suspension { JANSH, TISH_SET }

data class Pt(val xCm: Double, val yCm: Double)

/**
 * A door or a window. It is drawn on the wall it belongs to: [offsetCm] is where
 * it starts along that wall, so the plan shows a real opening instead of a number
 * in a list, and the quantities follow the same area.
 */
data class Opening(
    val id: String,
    val widthCm: Int,
    val heightCm: Int,
    val count: Int = 1,
    val door: Boolean = true,
    /** Where it starts along the wall, from the wall's first corner. */
    val offsetCm: Int = 0,
    /** Which face of the shape it sits on: 0 is the long face the plan draws first. */
    val side: Int = 0
) {
    val areaM2: Double get() = (widthCm / 100.0) * (heightCm / 100.0) * count
}

/**
 * A column, a beam or anything solid standing inside the room. It is drawn on the
 * plan, and its area comes off the ceiling only when he flips [deduct]: a column
 * the boards run around is not the same as a bulkhead he still boards over.
 */
data class Obstacle(
    val id: String,
    val name: String = "",
    val xCm: Int = 0,
    val yCm: Int = 0,
    val wCm: Int = 40,
    val hCm: Int = 40,
    /** His switch. Off means it is only drawn and nothing is taken off. */
    val deduct: Boolean = false,
    /** A column stands up through the ceiling; a beam hangs under it. */
    val column: Boolean = true
) {
    val areaM2: Double get() = (wCm / 100.0) * (hCm / 100.0)
}

/**
 * The LED strip and the drivers a light cove needs. Off until he says so, and
 * every number here is his: the app proposes, it never decides.
 */
data class LedSpec(
    val enabled: Boolean = false,
    /** Watts per metre of the strip he buys. */
    val stripWPerM: Double = 9.6,
    /** What one driver carries, in watts. */
    val driverW: Double = 100.0,
    /** The strip is sold in rolls of this length. */
    val rollM: Double = 5.0,
    /** How much extra strip to buy. His number. */
    val sparePercent: Int = 10
)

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
    val deductFromParent: Boolean = true,
    /** Columns and beams drawn inside this shape. Each one has its own switch. */
    val obstacles: List<Obstacle> = emptyList(),
    /** LED strip and drivers for a light cove. Off until he turns it on. */
    val led: LedSpec = LedSpec(),
    /** Which geometry this shape is. Rectangle unless he picks another. */
    val shape: ShapeKind = ShapeKind.RECT,
    /** Circle: the radius he typed. Arc: the radius of the run's centre line. */
    val radiusCm: Int = 150,
    /** Arc: how far it sweeps, in degrees. */
    val sweepDeg: Int = 90,
    /** Stepped: how many steps he set. */
    val stepCount: Int = 3,
    /** Stepped: one step's width across the run. */
    val stepWidthCm: Int = 100,
    /** Stepped: how much deeper each step goes than the one before it. */
    val stepDepthCm: Int = 40,
    /** The detail pieces he added to this shape, each from his own numbers. */
    val details: List<Detail> = emptyList(),
    /** The colour he picked for this shape, or null for the colour of its kind of work. */
    val colorArgb: Int? = null,
    /**
     * Which surface this shape belongs to. His choice, per shape: a ceiling piece
     * hangs on a ceiling, a lining stands on a wall, and either of them can be put
     * on the floor if that is what he is doing.
     */
    val surface: Surface = Surface.CEILING,
    /** How far it stands off that surface, in cm. His number. */
    val offsetCm: Int = 0,
    /** Turned in quarter turns, and whether it is flipped, both around its own middle. */
    val rotDeg: Int = 0,
    val flip: Boolean = false,
    /** Locked: it cannot be dragged or deleted by accident, but it can still be edited by number. */
    val locked: Boolean = false,
    /**
     * A voice note he recorded for the workshop, as a file path on the phone. It
     * travels with the shape, so the man on site hears his words about that piece.
     */
    val noteAudio: String? = null
) {
    val faces: Int get() = type.faces

    companion object {
        /**
         * The same outline stretched to a new width and depth, so a typed number
         * moves the shape he drew instead of replacing it.
         */
        fun outlineScaledTo(outline: List<Pt>, wCm: Double, hCm: Double): List<Pt> {
            val w0 = outline.maxOf { it.xCm }
            val h0 = outline.maxOf { it.yCm }
            if (w0 <= 0.0 || h0 <= 0.0) return outline
            val kx = wCm / w0
            val ky = hCm / h0
            return outline.map { Pt(it.xCm * kx, it.yCm * ky) }
        }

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

/**
 * The surface a shape belongs to. It is a property of the shape, not a rule of the
 * app: the same shape can be hung on a ceiling, laid on the floor or stood on a wall.
 */
enum class Surface { FLOOR, CEILING, WALL }

/** Where a kind of work naturally belongs, before he moves it somewhere else. */
fun surfaceFor(type: WorkType): Surface = when (type) {
    WorkType.LINING_WALL, WorkType.PARTITION -> Surface.WALL
    WorkType.FLAT_CEILING, WorkType.LIGHT_COVE, WorkType.CURVE -> Surface.CEILING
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
    const val LED_STRIP = "led_strip"
    const val LED_DRIVER = "led_driver"

    fun boardKey(thicknessMm: Double): String = if (thicknessMm <= 10.0) BOARD_95 else BOARD_125
}
