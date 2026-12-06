package com.personal.peritafield.features.evidences.domain.usescases

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.cases.domain.repositories.CaseRepository
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.entities.LocationCheck
import com.personal.peritafield.features.evidences.domain.entities.NewEvidence
import com.personal.peritafield.features.evidences.domain.repositories.EvidenceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

const val MAX_PHOTOS_PER_EVIDENCE = 10          // mismo límite que la API
const val EVIDENCE_DESCRIPTION_MAX = 5000

class ObserveEvidencesUseCase @Inject constructor(private val repository: EvidenceRepository) {
    operator fun invoke(caseId: String): Flow<List<Evidence>> = repository.observeEvidences(caseId)
}

class ObserveEvidenceUseCase @Inject constructor(private val repository: EvidenceRepository) {
    operator fun invoke(evidenceId: String): Flow<Evidence?> = repository.observeEvidence(evidenceId)
}

/** Radio, medido desde la ubicación del indicio, dentro del cual se pueden agregar fotos (requisito del PDF). */
const val PHOTO_RADIUS_METERS = 50.0

/** Distancia entre donde estás y el indicio; la pantalla la muestra en vivo y habilita o no la cámara. */
class CheckPhotoRadiusUseCase @Inject constructor(private val evidences: EvidenceRepository) {
    suspend operator fun invoke(evidenceId: String, current: GeoPoint?): LocationCheck {
        val origin = evidences.observeEvidence(evidenceId).first()?.location
        if (origin == null || current == null) return LocationCheck(distanceMeters = null, withinRadius = false)
        val distance = origin.distanceTo(current)
        return LocationCheck(distance, distance <= PHOTO_RADIUS_METERS)
    }
}

/**
 * Agrega fotos a un indicio existente. Reglas: expediente abierto, indicio aún sin sincronizar (inmutabilidad
 * una vez en el servidor), máximo 10 fotos en total y capturadas dentro del radio de la ubicación del indicio.
 */
class AddPhotosToEvidenceUseCase @Inject constructor(
    private val cases: CaseRepository,
    private val evidences: EvidenceRepository,
) {
    suspend operator fun invoke(evidenceId: String, photoPaths: List<String>, current: GeoPoint?): Result<Evidence> {
        if (photoPaths.isEmpty()) return fail("photos", "Toma al menos una foto.")
        val evidence = evidences.observeEvidence(evidenceId).first() ?: return fail("evidence", "El indicio no existe.")
        val case = cases.observeCase(evidence.caseId).first() ?: return fail("case", "El expediente no existe.")
        if (!case.isOpen) return fail("case", "El expediente está cerrado y no admite cambios.")
        if (evidence.syncState != SyncState.PENDING) {
            return fail("evidence", "Este indicio ya se sincronizó y no se puede modificar.")
        }
        if (evidence.photos.size + photoPaths.size > MAX_PHOTOS_PER_EVIDENCE) {
            return fail("photos", "Máximo $MAX_PHOTOS_PER_EVIDENCE fotos por indicio.")
        }
        val origin = evidence.location ?: return fail("location", "El indicio no tiene ubicación, no se pueden agregar fotos.")
        if (current == null) return fail("location", "Espera a que el GPS obtenga tu ubicación.")
        val distance = origin.distanceTo(current)
        if (distance > PHOTO_RADIUS_METERS) {
            return fail("location", "Estás a ${distance.toInt()} m del indicio. Acércate a menos de ${PHOTO_RADIUS_METERS.toInt()} m.")
        }
        return evidences.addPhotos(evidenceId, photoPaths)
    }

    private fun fail(field: String, message: String) = Result.failure<Evidence>(ValidationException(field, message))
}

class SaveEvidenceUseCase @Inject constructor(
    private val cases: CaseRepository,
    private val evidences: EvidenceRepository,
) {
    suspend operator fun invoke(input: NewEvidence): Result<Evidence> {
        val description = input.description?.trim()?.takeIf { it.isNotEmpty() }
        val case = cases.observeCase(input.caseId).first()
            ?: return fail("case", "El expediente no existe.")
        if (!case.isOpen) return fail("case", "El expediente está cerrado y no admite más indicios.")
        if (input.photoPaths.isEmpty() && input.audioPath == null && description == null) {
            return fail("photos", "Agrega al menos una foto, un audio o una descripción.")
        }
        if (input.photoPaths.size > MAX_PHOTOS_PER_EVIDENCE) {
            return fail("photos", "Máximo $MAX_PHOTOS_PER_EVIDENCE fotos por indicio.")
        }
        if (description != null && description.length > EVIDENCE_DESCRIPTION_MAX) {
            return fail("description", "La descripción admite máximo $EVIDENCE_DESCRIPTION_MAX caracteres.")
        }
        return evidences.saveEvidence(input.copy(description = description))
    }

    private fun fail(field: String, message: String) = Result.failure<Evidence>(ValidationException(field, message))
}
