package com.soultechnologies.souledge.core

/**
 * A starting point, not a quote. Typical Egyptian retail figures so the money
 * columns are not empty on the first job; the contractor replaces them with what
 * he actually pays. Nothing here is fetched from a supplier, and the screen says
 * so and dates it.
 */
object StarterPrices {
    const val MONTH = "ديسمبر 2026"

    val map: Map<String, Double> = mapOf(
        MaterialKeys.BOARD_125 to 195.0,
        MaterialKeys.BOARD_95 to 165.0,
        MaterialKeys.OMEGA to 55.0,
        MaterialKeys.CD to 70.0,
        MaterialKeys.ANGLE to 45.0,
        MaterialKeys.TRACK to 60.0,
        MaterialKeys.STUD to 70.0,
        MaterialKeys.JANSH to 5.0,
        MaterialKeys.AKMON to 3.5,
        MaterialKeys.TISH to 35.0,
        MaterialKeys.ASFOUR to 4.0,
        MaterialKeys.SAMOULA to 1.5,
        MaterialKeys.GYPSUM_SCREW to 165.0,
        MaterialKeys.TEK_SCREW to 120.0,
        MaterialKeys.TAPE to 55.0,
        MaterialKeys.COMPOUND to 240.0,
        MaterialKeys.INSULATION to 110.0,
        MaterialKeys.BATANIA to 25.0
    )

    fun prices(): Prices = Prices(map = map, marginPercent = 25, starter = true)
}
