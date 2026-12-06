package com.personal.peritafield.features.review.data.datasources.remote.mapper

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.Iso
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.evidences.data.datasources.remote.models.FileDto
import com.personal.peritafield.features.evidences.domain.entities.EvidenceAudio
import com.personal.peritafield.features.evidences.domain.entities.EvidencePhoto
import com.personal.peritafield.features.review.data.datasources.remote.models.AnalysisDto
import com.personal.peritafield.features.review.data.datasources.remote.models.AnalystDto
import com.personal.peritafield.features.review.data.datasources.remote.models.AssignmentDto
import com.personal.peritafield.features.review.data.datasources.remote.models.ReviewCaseDto
import com.personal.peritafield.features.review.data.datasources.remote.models.ReviewEvidenceDto
import com.personal.peritafield.features.review.domain.entities.Analysis
import com.personal.peritafield.features.review.domain.entities.Analyst
import com.personal.peritafield.features.review.domain.entities.Assignment
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.entities.ReviewEvidence

private fun geo(lat: Double?, lon: Double?, acc: Double?) = if (lat != null && lon != null) GeoPoint(lat, lon, acc?.toFloat()) else null

private fun FileDto.toPhoto() = EvidencePhoto(id = id, localPath = null, remoteUrl = url, mimeType = mimeType, sizeBytes = sizeBytes, sha256 = sha256)

fun AnalystDto.toAnalyst() = Analyst(id, name, email)

fun AssignmentDto.toDomain() = Assignment(analystId, analystName, Iso.parse(assignedAt), deliveredAt?.let(Iso::parse))

fun AnalysisDto.toDomain() = Analysis(id, analystId, analystName, type, conclusions, Iso.parse(createdAt))

fun ReviewEvidenceDto.toDomain() = ReviewEvidence(
    id = id,
    capturedAt = Iso.parse(capturedAt),
    location = geo(latitude, longitude, accuracy),
    headingDegrees = heading?.toFloat(),
    description = description,
    photos = photos.map { it.toPhoto() },
    audio = audio?.let { EvidenceAudio(localPath = null, remoteUrl = it.url, durationMs = audioDurationMs ?: 0, sha256 = it.sha256) },
    analyses = analyses.map { it.toDomain() }.sortedBy { it.createdAt },
)

fun ReviewCaseDto.toDomain() = ReviewCase(
    id = id, folio = folio, title = title, description = description,
    status = CaseStatus.parse(status),
    openedAt = Iso.parse(openedAt), closedAt = closedAt?.let(Iso::parse),
    location = geo(latitude, longitude, accuracy),
    expertName = expertName,
    evidenceCount = evidenceCount, photoCount = photoCount, audioCount = audioCount,
    assignments = assignments.map { it.toDomain() },
    evidences = evidences.map { it.toDomain() }.sortedBy { it.capturedAt },
)
