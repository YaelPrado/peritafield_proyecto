package com.personal.peritafield.core.hardware.orientation.domain

import com.personal.peritafield.core.hardware.orientation.domain.model.HeadingModel
import kotlinx.coroutines.flow.Flow

interface OrientationRepository {
    fun isAvailable(): Boolean

    /**
     * Rumbo en tiempo real, muestreado cada [sampleMs] para no saturar la interfaz.
     * Falla con HardwareUnavailableException si el teléfono no tiene el sensor.
     */
    fun getHeadingStream(sampleMs: Long = 200L): Flow<HeadingModel>
}
