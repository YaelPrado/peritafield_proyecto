package com.personal.peritafield.features.evidences.data.datasources.remote.models

import kotlinx.serialization.Serializable

@Serializable
data class FileDto(
    val id: String,
    val mimeType: String,
    val sizeBytes: Long = 0,
    val sha256: String? = null,
    val url: String,
)

@Serializable
data class EvidenceDto(
    val id: String,
    val caseId: String,
    val capturedAt: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracy: Double? = null,
    val heading: Double? = null,
    val description: String? = null,
    val audioDurationMs: Long? = null,
    val photos: List<FileDto> = emptyList(),
    val audio: FileDto? = null,
)
