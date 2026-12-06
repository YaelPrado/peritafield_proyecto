package com.personal.peritafield.features.review.domain.usescases

import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.review.domain.entities.Analysis
import com.personal.peritafield.features.review.domain.entities.Analyst
import com.personal.peritafield.features.review.domain.entities.IntegrityResult
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.repositories.ReviewRepository
import javax.inject.Inject

const val ANALYSIS_TYPE_MAX = 50
const val CONCLUSIONS_MAX = 5000

private fun invalid(field: String, message: String) = Result.failure<Nothing>(ValidationException(field, message))

class ListReviewCasesUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(): Result<List<ReviewCase>> =
        repository.listCases().map { list -> list.sortedByDescending { it.openedAt } }
}

class GetReviewCaseUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(caseId: String): Result<ReviewCase> = repository.getCase(caseId)
}

class ListAnalystsUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(): Result<List<Analyst>> = repository.listAnalysts()
}

/** Supervisor: la primera asignación pasa el expediente de CLOSED a IN_ANALYSIS (lo hace la API). */
class AssignAnalystUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(caseId: String, analystId: String): Result<ReviewCase> {
        val case = repository.getCase(caseId).getOrElse { return Result.failure(it) }
        if (case.status != CaseStatus.CLOSED && case.status != CaseStatus.IN_ANALYSIS) {
            return invalid("case", "Solo se asignan analistas a expedientes cerrados o en análisis.")
        }
        if (case.assignments.any { it.analystId == analystId }) {
            return invalid("analyst", "Ese analista ya está asignado a este expediente.")
        }
        return repository.assignAnalyst(caseId, analystId)
    }
}

/** Supervisor: concluye solo si hay asignaciones y todos los analistas ya entregaron. */
class ConcludeCaseUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(caseId: String): Result<ReviewCase> {
        val case = repository.getCase(caseId).getOrElse { return Result.failure(it) }
        if (case.status != CaseStatus.IN_ANALYSIS) return invalid("case", "El expediente no está en análisis.")
        if (case.assignments.isEmpty()) return invalid("case", "Asigna al menos un analista antes de concluir.")
        if (!case.allDelivered) return invalid("case", "Faltan analistas por entregar sus resultados.")
        return repository.concludeCase(caseId)
    }
}

/** Analista: registra un resultado sobre un indicio de un expediente en análisis. */
class RegisterAnalysisUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(caseId: String, evidenceId: String, type: String, conclusions: String): Result<Analysis> {
        val cleanType = type.trim()
        val cleanConclusions = conclusions.trim()
        if (cleanType.isEmpty()) return invalid("type", "Indica el tipo de análisis.")
        if (cleanType.length > ANALYSIS_TYPE_MAX) return invalid("type", "El tipo admite máximo $ANALYSIS_TYPE_MAX caracteres.")
        if (cleanConclusions.isEmpty()) return invalid("conclusions", "Escribe las conclusiones.")
        if (cleanConclusions.length > CONCLUSIONS_MAX) return invalid("conclusions", "Las conclusiones admiten máximo $CONCLUSIONS_MAX caracteres.")
        val case = repository.getCase(caseId).getOrElse { return Result.failure(it) }
        if (case.status != CaseStatus.IN_ANALYSIS) return invalid("case", "Solo se registran resultados en expedientes en análisis.")
        return repository.registerAnalysis(caseId, evidenceId, cleanType, cleanConclusions)
    }
}

/** Analista: entrega sus resultados (necesita estar asignado, no haber entregado y tener al menos un resultado). */
class DeliverResultsUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(caseId: String, analystId: String): Result<ReviewCase> {
        val case = repository.getCase(caseId).getOrElse { return Result.failure(it) }
        if (case.status != CaseStatus.IN_ANALYSIS) return invalid("case", "El expediente no está en análisis.")
        val mine = case.assignments.firstOrNull { it.analystId == analystId }
            ?: return invalid("case", "No estás asignado a este expediente.")
        if (mine.isDelivered) return invalid("case", "Ya entregaste tus resultados.")
        if (case.evidences.none { e -> e.analyses.any { it.analystId == analystId } }) {
            return invalid("case", "Registra al menos un resultado antes de entregar.")
        }
        return repository.deliverResults(caseId)
    }
}

class VerifyFileIntegrityUseCase @Inject constructor(private val repository: ReviewRepository) {
    suspend operator fun invoke(remoteUrl: String, expectedSha256: String?): Result<IntegrityResult> {
        if (expectedSha256.isNullOrBlank()) return invalid("file", "El servidor no tiene huella registrada para este archivo.")
        return repository.verifyFile(remoteUrl, expectedSha256)
    }
}
