package com.personal.peritafield.features.cases.domain.usescases

import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.entities.CaseFilter
import com.personal.peritafield.features.cases.domain.entities.NewCase
import com.personal.peritafield.features.cases.domain.repositories.CaseRepository
import com.personal.peritafield.features.evidences.domain.repositories.EvidenceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

const val TITLE_MAX = 150
const val DESCRIPTION_MAX = 5000
const val FOLIO_MAX = 30

/** Mismo formato que acepta la API: letras, números y . _ / - */
private val FOLIO_REGEX = Regex("^[A-Za-z0-9._/-]{1,$FOLIO_MAX}$")

class ObserveCasesUseCase @Inject constructor(private val repository: CaseRepository) {
    operator fun invoke(filter: CaseFilter = CaseFilter()): Flow<List<Case>> = repository.observeCases(filter)
}

class ObserveCaseUseCase @Inject constructor(private val repository: CaseRepository) {
    operator fun invoke(caseId: String): Flow<Case?> = repository.observeCase(caseId)
}

class CreateCaseUseCase @Inject constructor(private val repository: CaseRepository) {
    suspend operator fun invoke(newCase: NewCase): Result<Case> {
        val title = newCase.title.trim()
        val description = newCase.description?.trim()?.takeIf { it.isNotEmpty() }
        val folio = newCase.folio?.trim()?.takeIf { it.isNotEmpty() }
        if (folio != null && !FOLIO_REGEX.matches(folio)) {
            return Result.failure(ValidationException("folio", "El folio solo admite letras, números y . _ / - (máximo $FOLIO_MAX)."))
        }
        if (title.isEmpty()) return Result.failure(ValidationException("title", "Escribe un título para el expediente."))
        if (title.length > TITLE_MAX) {
            return Result.failure(ValidationException("title", "El título admite máximo $TITLE_MAX caracteres."))
        }
        if (description != null && description.length > DESCRIPTION_MAX) {
            return Result.failure(ValidationException("description", "La descripción admite máximo $DESCRIPTION_MAX caracteres."))
        }
        return repository.createCase(newCase.copy(folio = folio, title = title, description = description))
    }
}

/**
 * Cierra un expediente. Reglas: está abierto y todo (expediente + indicios) ya llegó al servidor,
 * porque un expediente cerrado no admite más indicios.
 */
class CloseCaseUseCase @Inject constructor(
    private val cases: CaseRepository,
    private val evidences: EvidenceRepository,
) {
    suspend operator fun invoke(caseId: String): Result<Case> {
        val case = cases.observeCase(caseId).first()
            ?: return Result.failure(ValidationException("case", "El expediente no existe."))
        if (!case.isOpen) return Result.failure(ValidationException("case", "El expediente ya está cerrado."))
        if (case.syncState != SyncState.SYNCED || evidences.observeEvidences(caseId).first().any { it.syncState != SyncState.SYNCED }) {
            return Result.failure(
                ValidationException("case", "Sincroniza todos los indicios antes de cerrar el expediente."),
            )
        }
        return cases.closeCase(caseId)
    }
}
