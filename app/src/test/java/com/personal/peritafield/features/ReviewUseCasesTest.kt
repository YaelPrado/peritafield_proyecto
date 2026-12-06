package com.personal.peritafield.features

import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.review.domain.entities.Analysis
import com.personal.peritafield.features.review.domain.entities.Analyst
import com.personal.peritafield.features.review.domain.entities.Assignment
import com.personal.peritafield.features.review.domain.entities.IntegrityResult
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.entities.ReviewEvidence
import com.personal.peritafield.features.review.domain.repositories.ReviewRepository
import com.personal.peritafield.features.review.domain.usescases.AssignAnalystUseCase
import com.personal.peritafield.features.review.domain.usescases.ConcludeCaseUseCase
import com.personal.peritafield.features.review.domain.usescases.DeliverResultsUseCase
import com.personal.peritafield.features.review.domain.usescases.RegisterAnalysisUseCase
import com.personal.peritafield.features.review.domain.usescases.VerifyFileIntegrityUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun assignment(id: String, delivered: Boolean) = Assignment(id, "Analista $id", 0L, if (delivered) 1L else null)

private fun analysis(by: String) = Analysis("a-$by", by, "Analista $by", "BALISTICA", "ok", 5L)

private fun reviewCase(
    status: CaseStatus = CaseStatus.IN_ANALYSIS,
    assignments: List<Assignment> = emptyList(),
    analysesBy: List<String> = emptyList(),
) = ReviewCase(
    id = "c1", folio = "PF-1", title = "T", description = null, status = status, openedAt = 0L, closedAt = null,
    location = null, expertName = null, evidenceCount = 1, photoCount = 0, audioCount = 0,
    assignments = assignments,
    evidences = listOf(ReviewEvidence("e1", 0L, null, null, null, emptyList(), null, analysesBy.map(::analysis))),
)

private class FakeReviewRepository(var case: ReviewCase) : ReviewRepository {
    val calls = mutableListOf<String>()
    override suspend fun listCases() = Result.success(listOf(case))
    override suspend fun getCase(caseId: String) = Result.success(case)
    override suspend fun listAnalysts() = Result.success(emptyList<Analyst>())
    override suspend fun assignAnalyst(caseId: String, analystId: String): Result<ReviewCase> { calls += "assign:$analystId"; return Result.success(case) }
    override suspend fun concludeCase(caseId: String): Result<ReviewCase> { calls += "conclude"; return Result.success(case) }
    override suspend fun registerAnalysis(caseId: String, evidenceId: String, type: String, conclusions: String): Result<Analysis> {
        calls += "analysis:$type:$conclusions"; return Result.success(analysis("x"))
    }
    override suspend fun deliverResults(caseId: String): Result<ReviewCase> { calls += "deliver"; return Result.success(case) }
    override suspend fun verifyFile(remoteUrl: String, expectedSha256: String) =
        Result.success(IntegrityResult(expectedSha256, "abc"))
}

private fun Result<*>.field(): String? = (exceptionOrNull() as? ValidationException)?.field

class SupervisorUseCasesTest {
    @Test fun `asignar solo en cerrado o en analisis y sin repetir analista`() = runBlocking {
        val open = FakeReviewRepository(reviewCase(CaseStatus.OPEN))
        assertEquals("case", AssignAnalystUseCase(open)("c1", "an1").field())
        val concluded = FakeReviewRepository(reviewCase(CaseStatus.CONCLUDED))
        assertEquals("case", AssignAnalystUseCase(concluded)("c1", "an1").field())

        val repo = FakeReviewRepository(reviewCase(CaseStatus.CLOSED))
        assertTrue(AssignAnalystUseCase(repo)("c1", "an1").isSuccess)
        assertEquals(listOf("assign:an1"), repo.calls)

        val dup = FakeReviewRepository(reviewCase(assignments = listOf(assignment("an1", false))))
        assertEquals("analyst", AssignAnalystUseCase(dup)("c1", "an1").field())
        assertTrue(AssignAnalystUseCase(dup)("c1", "an2").isSuccess)
    }

    @Test fun `concluir exige asignaciones y que todos hayan entregado`() = runBlocking {
        val none = FakeReviewRepository(reviewCase())
        assertEquals("case", ConcludeCaseUseCase(none)("c1").field())
        val partial = FakeReviewRepository(reviewCase(assignments = listOf(assignment("a", true), assignment("b", false))))
        assertEquals("case", ConcludeCaseUseCase(partial)("c1").field()); assertTrue(partial.calls.isEmpty())
        val ready = FakeReviewRepository(reviewCase(assignments = listOf(assignment("a", true), assignment("b", true))))
        assertTrue(ConcludeCaseUseCase(ready)("c1").isSuccess); assertEquals(listOf("conclude"), ready.calls)
        val notAnalysis = FakeReviewRepository(reviewCase(CaseStatus.CLOSED, listOf(assignment("a", true))))
        assertEquals("case", ConcludeCaseUseCase(notAnalysis)("c1").field())
    }
}

class AnalystUseCasesTest {
    @Test fun `el resultado exige tipo y conclusiones recortados`() = runBlocking {
        val repo = FakeReviewRepository(reviewCase())
        val uc = RegisterAnalysisUseCase(repo)
        assertEquals("type", uc("c1", "e1", "  ", "algo").field())
        assertEquals("type", uc("c1", "e1", "x".repeat(51), "algo").field())
        assertEquals("conclusions", uc("c1", "e1", "BALISTICA", "   ").field())
        assertEquals("conclusions", uc("c1", "e1", "BALISTICA", "x".repeat(5001)).field())
        assertTrue(uc("c1", "e1", " BALISTICA ", " concluyente ").isSuccess)
        assertEquals(listOf("analysis:BALISTICA:concluyente"), repo.calls)
    }

    @Test fun `solo se registran resultados con el expediente en analisis`() = runBlocking {
        val closed = FakeReviewRepository(reviewCase(CaseStatus.CLOSED))
        assertEquals("case", RegisterAnalysisUseCase(closed)("c1", "e1", "BALISTICA", "ok").field())
        val concluded = FakeReviewRepository(reviewCase(CaseStatus.CONCLUDED))
        assertEquals("case", RegisterAnalysisUseCase(concluded)("c1", "e1", "BALISTICA", "ok").field())
    }

    @Test fun `entregar exige estar asignado, no haber entregado y tener un resultado`() = runBlocking {
        val notMine = FakeReviewRepository(reviewCase(assignments = listOf(assignment("otro", false))))
        assertEquals("case", DeliverResultsUseCase(notMine)("c1", "yo").field())
        val already = FakeReviewRepository(reviewCase(assignments = listOf(assignment("yo", true)), analysesBy = listOf("yo")))
        assertEquals("case", DeliverResultsUseCase(already)("c1", "yo").field())
        val noResults = FakeReviewRepository(reviewCase(assignments = listOf(assignment("yo", false))))
        assertEquals("case", DeliverResultsUseCase(noResults)("c1", "yo").field())
        val ok = FakeReviewRepository(reviewCase(assignments = listOf(assignment("yo", false)), analysesBy = listOf("yo")))
        assertTrue(DeliverResultsUseCase(ok)("c1", "yo").isSuccess); assertEquals(listOf("deliver"), ok.calls)
    }

    @Test fun `la verificacion compara huellas y exige que el servidor tenga una`() = runBlocking {
        val uc = VerifyFileIntegrityUseCase(FakeReviewRepository(reviewCase()))
        assertEquals("file", uc("/api/files/1", null).field())
        assertEquals("file", uc("/api/files/1", " ").field())
        val r = uc("/api/files/1", "ABC").getOrThrow()
        assertTrue(r.matches)                 // ignora mayúsculas
        assertFalse(IntegrityResult("aaa", "bbb").matches)
    }
}
