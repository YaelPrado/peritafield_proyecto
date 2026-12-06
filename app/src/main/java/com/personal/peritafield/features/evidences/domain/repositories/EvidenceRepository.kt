package com.personal.peritafield.features.evidences.domain.repositories

import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.entities.NewEvidence
import kotlinx.coroutines.flow.Flow

interface EvidenceRepository {
    /** Indicios del expediente, del más reciente al más antiguo. */
    fun observeEvidences(caseId: String): Flow<List<Evidence>>

    fun observeEvidence(evidenceId: String): Flow<Evidence?>

    /** Guarda el indicio en el teléfono (PENDING) en una sola transacción. */
    suspend fun saveEvidence(newEvidence: NewEvidence): Result<Evidence>

    /** Agrega fotos a un indicio que aún no se sincroniza. Misma transacción: o entran todas o ninguna. */
    suspend fun addPhotos(evidenceId: String, photoPaths: List<String>): Result<Evidence>
}
