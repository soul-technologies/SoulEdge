package com.soultechnologies.souledge.core

/** A saved job: its rooms, the customer, and what the customer paid. */
data class Project(
    val id: String,
    val name: String,
    val customer: String = "",
    val dateMs: Long = System.currentTimeMillis(),
    val rooms: List<Room> = emptyList(),
    val marginPercent: Int = 25,
    val paid: Double = 0.0
) {
    val takeoffs: List<Takeoff> get() = rooms.map { Calc.takeoff(it) }
    val areaM2: Double get() = rooms.sumOf { Calc.area(it) }

    fun lines(): List<TakeoffLine> = Calc.aggregate(takeoffs)

    fun cost(prices: Prices): Double = lines().sumOf { it.salePieces.toDouble() * prices.price(it.priceKey) }

    fun quote(prices: Prices): Double = cost(prices) * (1.0 + marginPercent / 100.0)

    fun profit(prices: Prices): Double = quote(prices) - cost(prices)

    fun balance(prices: Prices): Double = quote(prices) - paid
}
