package com.personal.peritafield.features.review.domain.entities

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.evidences.domain.entities.EvidenceAudio
import com.personal.peritafield.features.evidences.domain.entities.EvidencePhoto

data class Analyst(val id: String, val name: String, val email: String)

/** Asignación de un analista a un expediente. [deliveredAt] != null cuando ya entregó sus resultados. */
data class Assignment(
    val analystId: String,
    val analystName: String,
    val assignedAt: Long,
    val deliveredAt: Long?,
) {
    val isDelivered: Boolean get() = deliveredAt != null
}

/** Resultado de un análisis sobre un indicio. */
data class Analysis(
    val id: String,
    val analystId: String,
    val analystName: String,
    val type: String,
    val conclusions: String,
    val createdAt: Long,
)

/** Indicio visto por supervisor o analista: todo viene del servidor (fotos por URL). */
data class ReviewEvidence(
    val id: String,
    val capturedAt: Long,
    val location: GeoPoint?,
    val headingDegrees: Float?,
    val description: String?,
    val photos: List<EvidencePhoto>,
    val audio: EvidenceAudio?,
    val analyses: List<Analysis>,
)

/** Expediente visto por supervisor o analista. En listas, [evidences] y [assignments] pueden venir vacíos. */
data class ReviewCase(
    val id: String,
    val folio: String,
    val title: String,
    val description: String?,
    val status: CaseStatus,
    val openedAt: Long,
    val closedAt: Long?,
    val location: GeoPoint?,
    val expertName: String?,
    val evidenceCount: Int,
    val photoCount: Int,
    val audioCount: Int,
    val assignments: List<Assignment>,
    val evidences: List<ReviewEvidence>,
) {
    val allDelivered: Boolean get() = assignments.isNotEmpty() && assignments.all { it.isDelivered }
}

/** Resultado de comparar la huella SHA-256 del servidor con la del archivo descargado. */
data class IntegrityResult(val expectedSha256: String, val actualSha256: String) {
    val matches: Boolean get() = expectedSha256.equals(actualSha256, ignoreCase = true)
}

/** Filtro de la lista de supervisor/analista. */
enum class ReviewFilter(val statuses: Set<CaseStatus>) {
    ALL(CaseStatus.entries.toSet()),
    PENDING_ASSIGNMENT(setOf(CaseStatus.CLOSED)),
    IN_ANALYSIS(setOf(CaseStatus.IN_ANALYSIS)),
    CONCLUDED(setOf(CaseStatus.CONCLUDED)),
}
