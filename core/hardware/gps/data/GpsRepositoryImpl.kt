package com.personal.peritafield.core.hardware.gps.data

import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.hardware.gps.domain.GpsRepository
import com.personal.peritafield.core.hardware.gps.domain.model.LocationModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

class GpsRepositoryImpl @Inject constructor(
    private val dataSource: GpsDataSource,
) : GpsRepository {

    override fun hasGpsFeature(): Boolean = dataSource.hasGpsFeature()

    override fun isLocationEnabled(): Boolean = dataSource.isLocationEnabled()

    override fun getLocationStream(intervalMs: Long, maxAccuracyMeters: Float): Flow<LocationModel> =
        dataSource.getLocationStream(intervalMs)
            .map { it.toDomain() }
            .filter { it.isAccurateEnough(maxAccuracyMeters) }

    override suspend fun getCurrentLocation(maxAccuracyMeters: Float): Result<LocationModel> =
        runCatchingCancellable {
            val location = dataSource.getCurrentLocation()?.toDomain()
                ?: throw IllegalStateException("No se pudo obtener la ubicación. Intenta al aire libre.")
            if (!location.isAccurateEnough(maxAccuracyMeters)) {
                throw IllegalStateException("Precisión insuficiente (±${location.accuracy?.toInt()} m). Espera unos segundos e intenta de nuevo.")
            }
            location
        }

    // Una lectura sin precisión informada no se puede garantizar: se descarta.
    private fun LocationModel.isAccurateEnough(max: Float): Boolean = accuracy?.let { it <= max } ?: false
}
