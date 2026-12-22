package com.soultechnologies.souledge.core

/**
 * A photo of the job: the room before the boards, the plan he measured, a detail.
 * The file lives in the app's own folder, so it survives the gallery app clearing
 * a cache and it goes wherever the job goes.
 */
data class ProjectPhoto(
    val id: String,
    val path: String,
    val caption: String = "",
    val addedMs: Long = System.currentTimeMillis()
)

/** A note he types on the job: what the customer asked for, what to bring next time. */
data class ProjectNote(
    val id: String,
    val text: String,
    val addedMs: Long = System.currentTimeMillis()
)

/**
 * A photo put under the drawing: he photographs the room or a printed plan and
 * draws on top of it. [cmPerPx] is the scale, and it stays 0 until he measures
 * one known length on the photo - the app does not guess a scale.
 */
data class Backdrop(
    val path: String,
    val pixelWidth: Int = 0,
    val pixelHeight: Int = 0,
    /** Centimetres per photo pixel. 0 means not measured yet. */
    val cmPerPx: Double = 0.0,
    /** The two points he marked on the photo, in photo pixels, and the real length between them. */
    val refAX: Double = 0.0,
    val refAY: Double = 0.0,
    val refBX: Double = 0.0,
    val refBY: Double = 0.0,
    val refCm: Double = 0.0
) {
    val measured: Boolean get() = cmPerPx > 0.0

    /** What the photo covers on the plan, in centimetres. */
    val worldWCm: Double get() = pixelWidth * cmPerPx
    val worldHCm: Double get() = pixelHeight * cmPerPx

    companion object {
        /** Before he measures: a photo is drawn at 1 px = 0.5 cm and says so. */
        const val GUESS_CM_PER_PX = 0.5
    }
}

/** A saved job: its rooms, the customer, and what the customer paid. */
data class Project(
    val id: String,
    val name: String,
    val customer: String = "",
    /** The customer's phone, kept with the job so the quote can be sent without looking it up. */
    val customerPhone: String = "",
    /** The site address, kept with the job. */
    val customerAddress: String = "",
    val dateMs: Long = System.currentTimeMillis(),
    val rooms: List<Room> = emptyList(),
    val marginPercent: Int = 25,
    val paid: Double = 0.0,
    /** Quantities the contractor changed by hand, keyed by takeoff line. His numbers, not ours. */
    val overrides: Map<String, Int> = emptyMap(),
    /** Photos of the job. */
    val photos: List<ProjectPhoto> = emptyList(),
    /** Notes on the job. */
    val notes: List<ProjectNote> = emptyList(),
    /** A photo put under the drawing, when he wants to draw over one. */
    val backdrop: Backdrop? = null,
    /** The template this job started from, so the screen can say where it came from. */
    val templateId: String? = null,
    /** Extra lines he adds to this job by hand: his material, his quantity. */
    val extras: List<ExtraLine> = emptyList(),
    /** The warnings he has already read and put away. His dismissals, kept with the job. */
    val dismissedWarnings: Set<String> = emptySet(),
    /**
     * The drawing scale: one centimetre on the paper is this many centimetres in the
     * room. 100 means 1 cm on paper = 1 m. It governs the drawing and the readout;
     * the quantities stay real, because a board is a board.
     */
    val scaleDenominator: Int = 100
) {
    /** Every shape's takeoff, with what is nested inside it taken off first. */
    val takeoffs: List<Takeoff> get() = Calc.projectTakeoffs(rooms)

    /** What the job really bills: each shape's own area minus what he asked to deduct. */
    val areaM2: Double get() = rooms.sumOf { Calc.netArea(it, rooms) }

    fun lines(): List<TakeoffLine> {
        val calculated = Calc.aggregate(takeoffs).map { l ->
            val mine = overrides[l.key]
            if (mine != null) {
                l.copy(salePieces = mine, overridden = true, calculatedPieces = l.salePieces)
            } else {
                l
            }
        }
        // The lines he added by hand, on their own row, with his own quantity.
        val added = extras.map { e ->
            val key = "extra-" + e.id
            val qty = overrides[key] ?: e.qty
            TakeoffLine(
                key = key,
                nameAr = e.nameAr,
                nameEn = e.nameEn,
                unitAr = e.unitAr,
                unitEn = e.unitEn,
                rawExact = e.qty.toDouble(),
                exact = e.qty.toDouble(),
                saleUnitAr = e.unitAr,
                saleUnitEn = e.unitEn,
                packSize = 1.0,
                salePieces = qty,
                calculatedPieces = e.qty,
                priceKey = e.priceKey,
                steps = emptyList(),
                overridden = overrides.containsKey(key),
                ownNumberAr = "الكمية رقمك أنت",
                ownNumberEn = "The quantity is your number",
                order = 90
            )
        }
        return calculated + added
    }

    fun cost(prices: Prices): Double = lines().sumOf { it.salePieces.toDouble() * prices.price(it.priceKey) }

    fun quote(prices: Prices): Double = cost(prices) * (1.0 + marginPercent / 100.0)

    fun profit(prices: Prices): Double = quote(prices) - cost(prices)

    fun balance(prices: Prices): Double = quote(prices) - paid

    /** The customer's line as one string, for the quote and the client page. */
    val customerLine: String
        get() = listOf(customer, customerPhone, customerAddress)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
}

/**
 * A line he adds to a job by hand: his own material, his own quantity. It keeps its
 * own name and unit, so it still reads right even if he later renames or removes
 * the material it was made from.
 */
data class ExtraLine(
    val id: String,
    val nameAr: String,
    val nameEn: String = nameAr,
    val unitAr: String = "قطعة",
    val unitEn: String = "pc",
    val qty: Int = 1,
    val priceKey: String = ""
)
