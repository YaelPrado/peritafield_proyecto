package com.personal.peritafield.core.hardware.gps.domain

import com.personal.peritafield.core.hardware.gps.domain.model.LocationModel
import kotlinx.coroutines.flow.Flow

interface GpsRepository {
    fun hasGpsFeature(): Boolean

    /** false si el usuario tiene apagada la ubicación del sistema. */
    fun isLocationEnabled(): Boolean

    /**
     * Lecturas continuas. Se descartan las de baja precisión (peor que [maxAccuracyMeters]).
     * Falla con SecurityException (sin permiso) o HardwareUnavailableException (sin GPS o apagado).
     */
    fun getLocationStream(
        intervalMs: Long = 2000L,
        maxAccuracyMeters: Float = DEFAULT_MAX_ACCURACY_M,
    ): Flow<LocationModel>

    /** Una sola lectura (por ejemplo, al crear un expediente). */
    suspend fun getCurrentLocation(maxAccuracyMeters: Float = DEFAULT_MAX_ACCURACY_M): Result<LocationModel>

    companion object {
        const val DEFAULT_MAX_ACCURACY_M = 50f
    }
}
