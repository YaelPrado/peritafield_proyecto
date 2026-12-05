package com.personal.peritafield.core.hardware.camera.data

import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.di.IoDispatcher
import com.personal.peritafield.core.di.MainDispatcher
import com.personal.peritafield.core.hardware.camera.domain.CameraRepository
import com.personal.peritafield.core.hardware.camera.domain.model.PhotoModel
import com.personal.peritafield.core.storage.EvidenceFileStorage
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class CameraRepositoryImpl @Inject constructor(
    private val dataSource: CameraDataSource,
    private val storage: EvidenceFileStorage,
    @IoDispatcher private val io: CoroutineDispatcher,
    @MainDispatcher private val main: CoroutineDispatcher,
) : CameraRepository {

    override fun isCameraAvailable(): Boolean = dataSource.isAvailable()

    override suspend fun capturePhoto(): Result<PhotoModel> = runCatchingCancellable {
        val capturedAt = System.currentTimeMillis()
        // CameraX exige el hilo principal para disparar la captura.
        val file = withContext(main) { dataSource.takePhoto() }
        withContext(io) { file.toPhotoModel(capturedAt) }
    }

    override suspend fun deletePhoto(path: String) {
        withContext(io) { storage.delete(path) }
    }
}
