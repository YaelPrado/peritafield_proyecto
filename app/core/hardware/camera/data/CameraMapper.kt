package com.personal.peritafield.core.hardware.camera.data

import com.personal.peritafield.core.hardware.camera.domain.model.PhotoModel
import java.io.File

fun File.toPhotoModel(capturedAt: Long): PhotoModel =
    PhotoModel(path = absolutePath, capturedAt = capturedAt, sizeBytes = length())
