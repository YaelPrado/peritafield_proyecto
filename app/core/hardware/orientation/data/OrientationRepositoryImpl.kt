package com.personal.peritafield.core.hardware.orientation.data

import com.personal.peritafield.core.hardware.orientation.domain.OrientationRepository
import com.personal.peritafield.core.hardware.orientation.domain.model.HeadingModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.sample

class OrientationRepositoryImpl @Inject constructor(
    private val dataSource: OrientationDataSource,
) : OrientationRepository {

    override fun isAvailable(): Boolean = dataSource.isAvailable()

    @OptIn(FlowPreview::class)
    override fun getHeadingStream(sampleMs: Long): Flow<HeadingModel> =
        dataSource.getAzimuthStream()
            .sample(sampleMs)
            .map { it.toHeadingModel() }
            .distinctUntilChanged()
}
