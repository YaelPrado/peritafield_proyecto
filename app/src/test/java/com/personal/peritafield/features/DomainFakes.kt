package com.personal.peritafield.features

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.features.auth.domain.entities.Enrollment
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.repositories.AuthRepository
import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.entities.CaseFilter
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.cases.domain.entities.NewCase
import com.personal.peritafield.features.cases.domain.repositories.CaseRepository
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.entities.EvidencePhoto
import com.personal.peritafield.features.evidences.domain.entities.NewEvidence
import com.personal.peritafield.features.evidences.domain.repositories.EvidenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

fun aCase(
    id: String = "c1",
    status: CaseStatus = CaseStatus.OPEN,
    sync: SyncState = SyncState.SYNCED,
    location: GeoPoint? = null,
) = Case(id, "PF-1", "Título", null, status, 0L, null, location, 0, 0, 0, sync)

fun aPhoto(id: String) = EvidencePhoto(id, "/p/$id.jpg", null, "image/jpeg", 1, null)

fun anEvidence(
    id: String = "e1",
    sync: SyncState = SyncState.SYNCED,
    location: GeoPoint? = null,
    photos: Int = 0,
) = Evidence(id, "c1", 0L, location, null, "desc", List(photos) { aPhoto("p$it") }, null, sync)

class FakeCaseRepository(initial: List<Case> = emptyList()) : CaseRepository {
    val cases = MutableStateFlow(initial)
    var created: NewCase? = null
    var closedId: String? = null

    override fun observeCases(filter: CaseFilter): Flow<List<Case>> = cases
    override fun observeCase(caseId: String): Flow<Case?> = cases.map { list -> list.firstOrNull { it.id == caseId } }
    override suspend fun createCase(newCase: NewCase): Result<Case> {
        created = newCase
        return Result.success(aCase(sync = SyncState.PENDING))
    }
    override suspend fun closeCase(caseId: String): Result<Case> {
        closedId = caseId
        return Result.success(aCase(caseId, CaseStatus.CLOSED))
    }
}

class FakeEvidenceRepository(initial: List<Evidence> = emptyList()) : EvidenceRepository {
    val evidences = MutableStateFlow(initial)
    var saved: NewEvidence? = null
    var addedPhotos: List<String>? = null

    override fun observeEvidences(caseId: String): Flow<List<Evidence>> = evidences
    override fun observeEvidence(evidenceId: String): Flow<Evidence?> = evidences.map { l -> l.firstOrNull { it.id == evidenceId } }
    override suspend fun saveEvidence(newEvidence: NewEvidence): Result<Evidence> {
        saved = newEvidence
        return Result.success(anEvidence(sync = SyncState.PENDING))
    }
    override suspend fun addPhotos(evidenceId: String, photoPaths: List<String>): Result<Evidence> {
        addedPhotos = photoPaths
        return Result.success(anEvidence(evidenceId, SyncState.PENDING))
    }
}

class FakeAuthRepository : AuthRepository {
    /** Sesión simulada: cámbiala para probar casos que dependen del usuario con sesión. */
    val user = MutableStateFlow<User?>(null)
    override val currentUser: Flow<User?> = user
    var loginCalls = 0
    var registerCalls = 0
    var lastEnrollment: Enrollment? = null
    /** Si se pone, [register] responde esto (por ejemplo, un error de la API). */
    var registerResult: Result<User>? = null
    var loginResult: Result<User>? = null
    override suspend fun login(email: String, password: String): Result<User> {
        loginCalls++
        return loginResult ?: Result.success(User("u", "Perito", email))
    }
    override suspend fun register(name: String, email: String, password: String, enrollment: Enrollment): Result<User> {
        registerCalls++
        lastEnrollment = enrollment
        return registerResult ?: Result.success(User("u", name, email))
    }
    override suspend fun logout() = Unit
}
