package com.personal.peritafield.features.cases.domain.repositories

import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.entities.CaseFilter
import com.personal.peritafield.features.cases.domain.entities.NewCase
import kotlinx.coroutines.flow.Flow

interface CaseRepository {
    /** Expedientes del usuario con sesión, del más reciente al más antiguo. Lee de Room (funciona sin red). */
    fun observeCases(filter: CaseFilter): Flow<List<Case>>

    /** null si el expediente no existe. */
    fun observeCase(caseId: String): Flow<Case?>

    /** Guarda en el teléfono (PENDING). La subida al servidor la hace la sincronización. */
    suspend fun createCase(newCase: NewCase): Result<Case>

    /** Cierra el expediente en el servidor y luego en local. Requiere red. */
    suspend fun closeCase(caseId: String): Result<Case>
}
