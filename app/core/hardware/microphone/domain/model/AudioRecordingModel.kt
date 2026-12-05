package com.personal.peritafield.core.hardware.microphone.domain.model

/** Nota de voz ya guardada. [durationMs] es lo que se envía como audioDurationMs a la API. */
data class AudioRecordingModel(
    val path: String,
    val durationMs: Long,
    val sizeBytes: Long,
)
