package com.personal.peritafield.features.review.domain.repositories

import com.personal.peritafield.features.review.domain.entities.Analysis
import com.personal.peritafield.features.review.domain.entities.Analyst
import com.personal.peritafield.features.review.domain.entities.IntegrityResult
import com.personal.peritafield.features.review.domain.entities.ReviewCase

/**
 * Operaciones de supervisor y analista. Trabajan en línea contra la API (sin Room): la API ya filtra por rol
 * (supervisor: todos; analista: los asignados). Cada operación que cambia algo devuelve el expediente actualizado.
 */
interface ReviewRepository {
    suspend fun listCases(): Result<List<ReviewCase>>
    suspend fun getCase(caseId: String): Result<ReviewCase>

    suspend fun listAnalysts(): Result<List<Analyst>>
    suspend fun assignAnalyst(caseId: String, analystId: String): Result<ReviewCase>
    suspend fun concludeCase(caseId: String): Result<ReviewCase>

    suspend fun registerAnalysis(caseId: String, evidenceId: String, type: String, conclusions: String): Result<Analysis>
    suspend fun deliverResults(caseId: String): Result<ReviewCase>

    /** Descarga el archivo y calcula su SHA-256 para compararlo con el que guardó el servidor. */
    suspend fun verifyFile(remoteUrl: String, expectedSha256: String): Result<IntegrityResult>
}
