package com.personal.peritafield.core.hardware.gps.domain.model

/**
 * Lectura de ubicación. [accuracy] es el radio de error en metros (null si el sistema no lo informa).
 * [isMock] indica una ubicación simulada: para evidencia pericial conviene advertirlo o rechazarla.
 */
data class LocationModel(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val accuracy: Float? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isMock: Boolean = false,
)
