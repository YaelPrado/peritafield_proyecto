package com.personal.peritafield.core.common

import com.personal.peritafield.core.hardware.gps.domain.model.LocationModel
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Punto geográfico. [accuracy] es el error en metros (null si no se conoce). */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float? = null,
) {
    /** Distancia en metros por el método haversine. */
    fun distanceTo(other: GeoPoint): Double {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(other.latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(other.longitude - longitude)
        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_M * asin(sqrt(a))
    }

    private companion object {
        const val EARTH_RADIUS_M = 6_371_000.0
    }
}

fun LocationModel.toGeoPoint(): GeoPoint = GeoPoint(latitude, longitude, accuracy)
