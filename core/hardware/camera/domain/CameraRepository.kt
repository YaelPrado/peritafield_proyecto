package com.personal.peritafield.core.hardware.camera.domain

import com.personal.peritafield.core.hardware.camera.domain.model.PhotoModel

interface CameraRepository {
    fun isCameraAvailable(): Boolean

    /** Toma una foto con la vista previa activa y la guarda en el almacenamiento privado de la app. */
    suspend fun capturePhoto(): Result<PhotoModel>

    /** Borra una foto (por ejemplo, si el usuario cancela el registro del indicio). */
    suspend fun deletePhoto(path: String)
}
