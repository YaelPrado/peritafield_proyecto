package com.personal.peritafield.core.hardware.orientation.domain.model

enum class CardinalDirection(val abbreviation: String, val label: String) {
    NORTH("N", "Norte"),
    NORTH_EAST("NE", "Noreste"),
    EAST("E", "Este"),
    SOUTH_EAST("SE", "Sureste"),
    SOUTH("S", "Sur"),
    SOUTH_WEST("SO", "Suroeste"),
    WEST("O", "Oeste"),
    NORTH_WEST("NO", "Noroeste");

    companion object {
        /** Cada punto cardinal abarca 45°, centrado en su dirección (el Norte va de 337.5° a 22.5°). */
        fun fromDegrees(degrees: Float): CardinalDirection {
            val normalized = ((degrees % 360f) + 360f) % 360f
            return entries[((normalized + 22.5f) / 45f).toInt() % entries.size]
        }
    }
}
