package com.soultechnologies.souledge.core

/**
 * What the picture shows. A layer is a way of looking at the job, never a way of
 * costing it: the takeoff and the price always read every shape, so hiding the
 * walls to see the ceilings can never take money off the quote.
 */
object Layers {
    const val ALL = 0
    const val CEILINGS = 1
    const val SPOTS = 2
    const val WALLS = 3

    fun idsFor(rooms: List<Room>, layer: Int): Set<String> = when (layer) {
        // A cove is a ceiling piece, but he counts coves as spots, so the layers stay
        // disjoint: every shape is in one layer and hiding one layer never hides a
        // shape he expected to see in another.
        CEILINGS -> rooms.filter { it.type.isCeiling && it.type != WorkType.LIGHT_COVE }
            .map { it.id }.toSet()
        SPOTS -> rooms.filter { it.type == WorkType.LIGHT_COVE || it.type == WorkType.CURVE }
            .map { it.id }.toSet()
        WALLS -> rooms.filter { !it.type.isCeiling }.map { it.id }.toSet()
        else -> rooms.map { it.id }.toSet()
    }
}
