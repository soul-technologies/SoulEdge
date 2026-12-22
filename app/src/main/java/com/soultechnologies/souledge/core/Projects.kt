package com.soultechnologies.souledge.core

/** A saved job: its rooms, the customer, and what the customer paid. */
data class Project(
    val id: String,
    val name: String,
    val customer: String = "",
    val dateMs: Long = System.currentTimeMillis(),
    val rooms: List<Room> = emptyList(),
    val marginPercent: Int = 25,
    val paid: Double = 0.0,
    /** Quantities the contractor changed by hand, keyed by takeoff line. His numbers, not ours. */
    val overrides: Map<String, Int> = emptyMap()
) {
    /** Every shape's takeoff, with what is nested inside it taken off first. */
    val takeoffs: List<Takeoff> get() = Calc.projectTakeoffs(rooms)

    /** What the job really bills: each shape's own area minus what he asked to deduct. */
    val areaM2: Double get() = rooms.sumOf { Calc.netArea(it, rooms) }

    fun lines(): List<TakeoffLine> = Calc.aggregate(takeoffs).map { l ->
        val mine = overrides[l.key]
        if (mine != null) {
            l.copy(salePieces = mine, overridden = true, calculatedPieces = l.salePieces)
        } else {
            l
        }
    }

    fun cost(prices: Prices): Double = lines().sumOf { it.salePieces.toDouble() * prices.price(it.priceKey) }

    fun quote(prices: Prices): Double = cost(prices) * (1.0 + marginPercent / 100.0)

    fun profit(prices: Prices): Double = quote(prices) - cost(prices)

    fun balance(prices: Prices): Double = quote(prices) - paid
}
