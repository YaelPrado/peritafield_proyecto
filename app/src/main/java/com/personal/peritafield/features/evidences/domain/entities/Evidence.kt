package com.personal.peritafield.features.evidences.domain.entities

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.SyncState

/**
 * Foto de un indicio. Si se tomó en este teléfono hay [localPath]; si vino del servidor, [remoteUrl]
 * (ruta de la API, ver ApiUrls.absolute). [displayModel] es lo que se le pasa a Coil.
 */
data class EvidencePhoto(
    val id: String,
    val localPath: String?,
    val remoteUrl: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String?,
) {
    val displayModel: Any? get() = localPath ?: remoteUrl
}

data class EvidenceAudio(
    val localPath: String?,
    val remoteUrl: String?,
    val durationMs: Long,
    val sha256: String?,
)

/** Indicio: una captura de campo con fotos, audio y/o descripción, ubicación y rumbo. */
data class Evidence(
    val id: String,
    val caseId: String,
    val capturedAt: Long,
    val location: GeoPoint?,
    val headingDegrees: Float?,
    val description: String?,
    val photos: List<EvidencePhoto>,
    val audio: EvidenceAudio?,
    val syncState: SyncState,
    val syncError: String? = null,
)

/** Lo que entrega la pantalla de captura (rutas de archivos ya guardados en el teléfono). */
data class NewEvidence(
    val caseId: String,
    val photoPaths: List<String>,
    val audioPath: String?,
    val audioDurationMs: Long,
    val description: String?,
    val location: GeoPoint?,
    val headingDegrees: Float?,
)

/** Resultado de comparar la posición de captura con la del expediente. */
data class LocationCheck(val distanceMeters: Double?, val withinRadius: Boolean)
