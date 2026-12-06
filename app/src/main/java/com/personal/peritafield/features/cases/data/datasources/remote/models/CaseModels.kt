package com.personal.peritafield.features.cases.data.datasources.remote.models

import com.personal.peritafield.features.evidences.data.datasources.remote.models.EvidenceDto
import kotlinx.serialization.Serializable

@Serializable
data class CaseDto(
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
    val updatedAt: String? = null,
)

/** GET /cases/:id: el expediente con sus indicios. */
@Serializable
data class CaseDetailDto(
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
    val updatedAt: String? = null,
    val evidences: List<EvidenceDto> = emptyList(),
)

@Serializable
data class CreateCaseRequest(
    val id: String,
    val folio: String? = null,
    val title: String,
    val description: String? = null,
    val openedAt: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracy: Double? = null,
)

@Serializable
data class CloseCaseRequest(val closedAt: String)
