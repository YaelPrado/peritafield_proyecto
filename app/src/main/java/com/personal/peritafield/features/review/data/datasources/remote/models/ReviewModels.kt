package com.personal.peritafield.features.review.data.datasources.remote.models

import com.personal.peritafield.features.auth.data.datasources.remote.models.UserDto
import com.personal.peritafield.features.evidences.data.datasources.remote.models.FileDto
import kotlinx.serialization.Serializable

// Contrato propuesto en el README (sección 9.2). Todos los campos nuevos tienen valor por defecto,
// así la app no se rompe si la API los agrega poco a poco.

@Serializable
data class AnalysisDto(
    val id: String,
    val analystId: String,
    val analystName: String = "",
    val type: String,
    val conclusions: String,
    val createdAt: String,
)

@Serializable
data class AssignmentDto(
    val analystId: String,
    val analystName: String = "",
    val assignedAt: String,
    val deliveredAt: String? = null,
)

@Serializable
data class ReviewEvidenceDto(
    val id: String,
    val capturedAt: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracy: Double? = null,
    val heading: Double? = null,
    val description: String? = null,
    val audioDurationMs: Long? = null,
    val photos: List<FileDto> = emptyList(),
    val audio: FileDto? = null,
    val analyses: List<AnalysisDto> = emptyList(),
)

/** Sirve para lista (sin indicios ni asignaciones) y para detalle (con ellos). */
@Serializable
data class ReviewCaseDto(
    val id: String,
    val folio: String,
    val title: String,
    val description: String? = null,
    val status: String,
    val openedAt: String,
    val closedAt: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracy: Double? = null,
    val expertName: String? = null,
    val evidenceCount: Int = 0,
    val photoCount: Int = 0,
    val audioCount: Int = 0,
    val assignments: List<AssignmentDto> = emptyList(),
    val evidences: List<ReviewEvidenceDto> = emptyList(),
)

@Serializable data class AssignRequest(val analystId: String)
@Serializable data class AnalysisRequest(val type: String, val conclusions: String)

typealias AnalystDto = UserDto
