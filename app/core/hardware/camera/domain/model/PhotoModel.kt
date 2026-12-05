package com.personal.peritafield.core.hardware.camera.domain.model

/** Una fotografía ya guardada en el dispositivo. [path] es una ruta de archivo (sin tipos de Android). */
data class PhotoModel(
    val path: String,
    val capturedAt: Long,
    val sizeBytes: Long,
)
