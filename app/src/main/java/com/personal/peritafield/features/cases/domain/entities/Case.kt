package com.personal.peritafield.features.cases.domain.entities

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.SyncState

/**
 * Ciclo del expediente: OPEN → CLOSED (perito) → IN_ANALYSIS (supervisor asigna) → CONCLUDED (supervisor concluye).
 * Solo OPEN admite indicios; CONCLUDED es totalmente de solo lectura.
 */
enum class CaseStatus {
    OPEN, CLOSED, IN_ANALYSIS, CONCLUDED;

    /** Para el perito, "Cerrados" agrupa todo lo que ya no está abierto. */
    val isClosedGroup: Boolean get() = this != OPEN

    companion object {
        /** Estado desconocido (la API pudo agregar uno nuevo): se trata como cerrado, nunca como abierto. */
        fun parse(value: String?): CaseStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CLOSED
    }
}

/** Pestañas de la lista: Todos / Abiertos / Cerrados. */
enum class CaseTab(val statuses: Set<CaseStatus>) {
    ALL(CaseStatus.entries.toSet()),
    OPEN(setOf(CaseStatus.OPEN)),
    CLOSED(CaseStatus.entries.filter { it.isClosedGroup }.toSet()),
}

/** Totales del panel de inicio. */
data class CaseCounts(val total: Int, val open: Int, val closed: Int)

fun List<Case>.counts() = CaseCounts(total = size, open = count { it.status == CaseStatus.OPEN }, closed = count { it.status.isClosedGroup })

/** Expediente pericial. Las fechas son epoch en milisegundos. */
data class Case(
    val id: String,
    val folio: String,
    val title: String,
    val description: String?,
    val status: CaseStatus,
    val openedAt: Long,
    val closedAt: Long?,
    val location: GeoPoint?,
    val evidenceCount: Int,
    val photoCount: Int,
    val audioCount: Int,
    val syncState: SyncState,
    val syncError: String? = null,
) {
    val isOpen: Boolean get() = status == CaseStatus.OPEN
}

/** Datos que captura el usuario al abrir un expediente. */
data class NewCase(
    /** Folio escrito por el usuario; null = la app genera uno. */
    val folio: String? = null,
    val title: String,
    val description: String?,
    val location: GeoPoint?,
)

/** Filtro de la lista: texto (folio o título) y estados a mostrar. */
data class CaseFilter(
    val query: String = "",
    val statuses: Set<CaseStatus> = CaseTab.ALL.statuses,
)
