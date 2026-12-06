package com.personal.peritafield.features

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.auth.domain.entities.Enrollment
import com.personal.peritafield.features.auth.domain.usescases.LoginUseCase
import com.personal.peritafield.features.auth.domain.usescases.RegisterUseCase
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.cases.domain.entities.CaseTab
import com.personal.peritafield.features.cases.domain.entities.counts
import com.personal.peritafield.features.cases.domain.entities.NewCase
import com.personal.peritafield.features.cases.domain.usescases.CloseCaseUseCase
import com.personal.peritafield.features.cases.domain.usescases.CreateCaseUseCase
import com.personal.peritafield.features.evidences.domain.entities.NewEvidence
import com.personal.peritafield.features.evidences.domain.usescases.AddPhotosToEvidenceUseCase
import com.personal.peritafield.features.evidences.domain.usescases.CheckPhotoRadiusUseCase
import com.personal.peritafield.features.evidences.domain.usescases.SaveEvidenceUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun Result<*>.field(): String? = (exceptionOrNull() as? ValidationException)?.field

class AuthUseCasesTest {
    private val repo = FakeAuthRepository()

    @Test fun `login rechaza correo invalido sin llamar al servidor`() = runBlocking {
        val r = LoginUseCase(repo)("no-es-correo", "x")
        assertEquals("email", r.field()); assertEquals(0, repo.loginCalls)
    }

    @Test fun `login limpia espacios del correo`() = runBlocking {
        val r = LoginUseCase(repo)("  perito@correo.com ", "secreto")
        assertEquals("perito@correo.com", r.getOrThrow().email)
    }

    @Test fun `registro valida contrasena corta y confirmacion`() = runBlocking {
        val uc = RegisterUseCase(repo)
        val team = Enrollment.CreateTeam("Zona Norte")
        assertEquals("password", uc("Ana", "a@b.com", "corta", "corta", team).field())
        assertEquals("confirmation", uc("Ana", "a@b.com", "12345678", "87654321", team).field())
        assertEquals("name", uc("  ", "a@b.com", "12345678", "12345678", team).field())
        assertEquals(0, repo.registerCalls)
        assertTrue(uc("Ana", "a@b.com", "12345678", "12345678", team).isSuccess)
    }

    @Test fun `crear equipo exige un nombre razonable`() = runBlocking {
        val uc = RegisterUseCase(repo)
        assertEquals("teamName", uc("Ana", "a@b.com", "12345678", "12345678", Enrollment.CreateTeam(" ab ")).field())
        assertEquals("teamName", uc("Ana", "a@b.com", "12345678", "12345678", Enrollment.CreateTeam("x".repeat(81))).field())
        assertEquals(0, repo.registerCalls)
        assertTrue(uc("Ana", "a@b.com", "12345678", "12345678", Enrollment.CreateTeam("  Zona Norte ")).isSuccess)
        assertEquals(Enrollment.CreateTeam("Zona Norte"), repo.lastEnrollment)
    }

    @Test fun `unirse con codigo lo normaliza y rechaza codigos incompletos`() = runBlocking {
        val uc = RegisterUseCase(repo)
        assertEquals("inviteCode", uc("Ana", "a@b.com", "12345678", "12345678", Enrollment.JoinTeam("PF-7K3M")).field())
        assertEquals(0, repo.registerCalls)
        assertTrue(uc("Ana", "a@b.com", "12345678", "12345678", Enrollment.JoinTeam(" pf-7k3m 9qx2 ")).isSuccess)
        assertEquals(Enrollment.JoinTeam("PF-7K3M-9QX2"), repo.lastEnrollment)
    }
}

class CaseUseCasesTest {
    @Test fun `crear exige titulo y recorta textos`() = runBlocking {
        val repo = FakeCaseRepository()
        val uc = CreateCaseUseCase(repo)
        assertEquals("title", uc(NewCase(title = "   ", description = null, location = null)).field())
        assertEquals("title", uc(NewCase(title = "x".repeat(151), description = null, location = null)).field())
        assertTrue(uc(NewCase(title = "  Robo  ", description = "   ", location = null)).isSuccess)
        assertEquals("Robo", repo.created?.title)
        assertNull(repo.created?.description)
    }

    @Test fun `el folio opcional se valida y se recorta`() = runBlocking {
        val repo = FakeCaseRepository()
        val uc = CreateCaseUseCase(repo)
        assertEquals("folio", uc(NewCase("  PF 2026 ", "T", null, null)).field())
        assertEquals("folio", uc(NewCase("x".repeat(31), "T", null, null)).field())
        assertTrue(uc(NewCase(" PF-2026-005 ", "T", null, null)).isSuccess)
        assertEquals("PF-2026-005", repo.created?.folio)
        assertTrue(uc(NewCase("  ", "T", null, null)).isSuccess)
        assertNull(repo.created?.folio)
    }

    @Test fun `no se cierra con indicios sin sincronizar`() = runBlocking {
        val cases = FakeCaseRepository(listOf(aCase()))
        val evidences = FakeEvidenceRepository(listOf(anEvidence(sync = SyncState.PENDING)))
        val r = CloseCaseUseCase(cases, evidences)("c1")
        assertEquals("case", r.field()); assertNull(cases.closedId)
    }

    @Test fun `no se cierra si el expediente no esta sincronizado`() = runBlocking {
        val cases = FakeCaseRepository(listOf(aCase(sync = SyncState.PENDING)))
        assertTrue(CloseCaseUseCase(cases, FakeEvidenceRepository())("c1").isFailure)
    }

    @Test fun `se cierra cuando todo esta sincronizado`() = runBlocking {
        val cases = FakeCaseRepository(listOf(aCase()))
        val r = CloseCaseUseCase(cases, FakeEvidenceRepository(listOf(anEvidence())))("c1")
        assertTrue(r.isSuccess); assertEquals("c1", cases.closedId)
    }

    @Test fun `no se cierra dos veces`() = runBlocking {
        val cases = FakeCaseRepository(listOf(aCase(status = CaseStatus.CLOSED)))
        assertTrue(CloseCaseUseCase(cases, FakeEvidenceRepository())("c1").isFailure)
    }
}

class EvidenceUseCasesTest {
    private fun input(photos: List<String> = listOf("a.jpg"), audio: String? = null, desc: String? = null) =
        NewEvidence("c1", photos, audio, 0, desc, null, null)

    @Test fun `un indicio vacio se rechaza`() = runBlocking {
        val uc = SaveEvidenceUseCase(FakeCaseRepository(listOf(aCase())), FakeEvidenceRepository())
        assertEquals("photos", uc(input(photos = emptyList())).field())
    }

    @Test fun `solo descripcion o solo audio son validos`() = runBlocking {
        val repo = FakeEvidenceRepository()
        val uc = SaveEvidenceUseCase(FakeCaseRepository(listOf(aCase())), repo)
        assertTrue(uc(input(photos = emptyList(), desc = "  nota ")).isSuccess)
        assertEquals("nota", repo.saved?.description)
        assertTrue(uc(input(photos = emptyList(), audio = "a.m4a")).isSuccess)
    }

    @Test fun `maximo diez fotos`() = runBlocking {
        val uc = SaveEvidenceUseCase(FakeCaseRepository(listOf(aCase())), FakeEvidenceRepository())
        assertEquals("photos", uc(input(photos = List(11) { "$it.jpg" })).field())
        assertTrue(uc(input(photos = List(10) { "$it.jpg" })).isSuccess)
    }

    @Test fun `expediente cerrado o inexistente no admite indicios`() = runBlocking {
        val closed = SaveEvidenceUseCase(FakeCaseRepository(listOf(aCase(status = CaseStatus.CLOSED))), FakeEvidenceRepository())
        assertEquals("case", closed(input()).field())
        val missing = SaveEvidenceUseCase(FakeCaseRepository(), FakeEvidenceRepository())
        assertEquals("case", missing(input()).field())
    }

    // ---- fotos adicionales: radio medido desde la ubicación del INDICIO ----
    private val origin = GeoPoint(16.7500, -93.1200)
    private val near = GeoPoint(16.75020, -93.1200)   // ~22 m
    private val far = GeoPoint(16.7510, -93.1200)     // ~111 m

    private fun addUc(evidence: com.personal.peritafield.features.evidences.domain.entities.Evidence, case: com.personal.peritafield.features.cases.domain.entities.Case = aCase()) =
        AddPhotosToEvidenceUseCase(FakeCaseRepository(listOf(case)), FakeEvidenceRepository(listOf(evidence)))

    @Test fun `fotos adicionales dentro del radio se aceptan`() = runBlocking {
        val r = addUc(anEvidence(sync = SyncState.PENDING, location = origin))("e1", listOf("n.jpg"), near)
        assertTrue(r.isSuccess)
    }

    @Test fun `fotos adicionales fuera del radio se rechazan con la distancia`() = runBlocking {
        val r = addUc(anEvidence(sync = SyncState.PENDING, location = origin))("e1", listOf("n.jpg"), far)
        assertEquals("location", r.field())
        assertTrue((r.exceptionOrNull() as ValidationException).message!!.contains("m del indicio"))
    }

    @Test fun `sin GPS o sin ubicacion del indicio no se agregan fotos`() = runBlocking {
        assertEquals("location", addUc(anEvidence(sync = SyncState.PENDING, location = origin))("e1", listOf("n.jpg"), null).field())
        assertEquals("location", addUc(anEvidence(sync = SyncState.PENDING, location = null))("e1", listOf("n.jpg"), near).field())
    }

    @Test fun `un indicio sincronizado es inmutable`() = runBlocking {
        val r = addUc(anEvidence(sync = SyncState.SYNCED, location = origin))("e1", listOf("n.jpg"), near)
        assertEquals("evidence", r.field())
    }

    @Test fun `no se agregan fotos en expediente cerrado ni sobre el maximo`() = runBlocking {
        val pending = anEvidence(sync = SyncState.PENDING, location = origin)
        assertEquals("case", addUc(pending, aCase(status = CaseStatus.IN_ANALYSIS))("e1", listOf("n.jpg"), near).field())
        val full = anEvidence(sync = SyncState.PENDING, location = origin, photos = 10)
        assertEquals("photos", addUc(full)("e1", listOf("n.jpg"), near).field())
    }

    @Test fun `la distancia en vivo habilita la camara solo dentro de 50 m`() = runBlocking {
        val uc = CheckPhotoRadiusUseCase(FakeEvidenceRepository(listOf(anEvidence(location = origin))))
        assertTrue(uc("e1", near).withinRadius)
        val outside = uc("e1", far)
        assertFalse(outside.withinRadius)
        assertTrue(outside.distanceMeters!! in 100.0..120.0)
        assertFalse(uc("e1", null).withinRadius)
    }
}

class StatusAndRoleTest {
    @Test fun `un estado desconocido de la API nunca se toma como abierto`() {
        assertEquals(CaseStatus.OPEN, CaseStatus.parse("OPEN"))
        assertEquals(CaseStatus.IN_ANALYSIS, CaseStatus.parse("in_analysis"))
        assertEquals(CaseStatus.CONCLUDED, CaseStatus.parse("CONCLUDED"))
        assertEquals(CaseStatus.CLOSED, CaseStatus.parse("ARCHIVED"))
        assertEquals(CaseStatus.CLOSED, CaseStatus.parse(null))
    }

    @Test fun `la pestana Cerrados agrupa cerrado, en analisis y concluido`() {
        assertEquals(setOf(CaseStatus.CLOSED, CaseStatus.IN_ANALYSIS, CaseStatus.CONCLUDED), CaseTab.CLOSED.statuses)
        assertEquals(setOf(CaseStatus.OPEN), CaseTab.OPEN.statuses)
        assertEquals(4, CaseTab.ALL.statuses.size)
    }

    @Test fun `los contadores del panel suman bien`() {
        val list = listOf(aCase("1"), aCase("2"), aCase("3", CaseStatus.CLOSED), aCase("4", CaseStatus.IN_ANALYSIS), aCase("5", CaseStatus.CONCLUDED))
        val c = list.counts()
        assertEquals(5, c.total); assertEquals(2, c.open); assertEquals(3, c.closed)
    }

    @Test fun `un rol desconocido cae en perito`() {
        assertEquals(UserRole.SUPERVISOR, UserRole.parse("supervisor"))
        assertEquals(UserRole.ANALYST, UserRole.parse("ANALYST"))
        assertEquals(UserRole.EXPERT, UserRole.parse("ADMIN"))
        assertEquals(UserRole.EXPERT, UserRole.parse(null))
    }
}
