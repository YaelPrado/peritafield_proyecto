package com.personal.peritafield.features.evidences.data.datasources.local

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.database.EvidenceWithPhotosRelation
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.entities.EvidenceAudio
import com.personal.peritafield.features.evidences.domain.entities.EvidencePhoto

fun EvidenceWithPhotosRelation.toDomain(): Evidence {
    val e = evidence
    val hasAudio = e.audioLocalPath != null || e.audioRemoteUrl != null
    return Evidence(
        id = e.id,
        caseId = e.caseId,
        capturedAt = e.capturedAt,
        location = if (e.latitude != null && e.longitude != null) GeoPoint(e.latitude, e.longitude, e.accuracy) else null,
        headingDegrees = e.heading,
        description = e.description,
        photos = photos.sortedBy { it.position }.map {
            EvidencePhoto(it.id, it.localPath, it.remoteUrl, it.mimeType, it.sizeBytes, it.sha256)
        },
        audio = if (hasAudio) EvidenceAudio(e.audioLocalPath, e.audioRemoteUrl, e.audioDurationMs, e.audioSha256) else null,
        syncState = e.syncState,
        syncError = e.syncError,
    )
}
