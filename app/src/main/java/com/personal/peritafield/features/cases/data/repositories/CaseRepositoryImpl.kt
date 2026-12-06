package com.personal.peritafield.features.cases.data.repositories

import com.personal.peritafield.core.common.IdGenerator
import com.personal.peritafield.core.common.Iso
import com.personal.peritafield.core.common.NotAuthenticatedException
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.database.CaseDao
import com.personal.peritafield.core.database.CaseEntity
import com.personal.peritafield.core.network.ApiCaller
import com.personal.peritafield.core.storage.SessionStorage
import com.personal.peritafield.features.cases.data.datasources.local.toDomain
import com.personal.peritafield.features.cases.data.datasources.remote.api.CasesApi
import com.personal.peritafield.features.cases.data.datasources.remote.mapper.toEntity
import com.personal.peritafield.features.cases.data.datasources.remote.models.CloseCaseRequest
import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.entities.CaseFilter
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.cases.domain.entities.NewCase
import com.personal.peritafield.features.cases.domain.repositories.CaseRepository
import java.time.Clock
import java.time.Instant
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Singleton
class CaseRepositoryImpl @Inject constructor(
    private val dao: CaseDao,
    private val api: CasesApi,
    private val apiCaller: ApiCaller,
    private val session: SessionStorage,
    private val ids: IdGenerator,
    private val clock: Clock,
) : CaseRepository {

    private val ownerId: String get() = session.currentUserId() ?: throw NotAuthenticatedException()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeCases(filter: CaseFilter): Flow<List<Case>> =
        session.session.flatMapLatest { s ->
            if (s == null || filter.statuses.isEmpty()) {
                flowOf(emptyList())
            } else {
                dao.observeRows(s.userId, filter.statuses.map { it.name }, filter.query.trim().escapeLike())
                    .map { rows -> rows.map { it.toDomain() } }
            }
        }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeCase(caseId: String): Flow<Case?> =
        session.session.flatMapLatest { s ->
            if (s == null) flowOf(null) else dao.observeRow(caseId, s.userId).map { it?.toDomain() }
        }

    override suspend fun createCase(newCase: NewCase): Result<Case> = runCatchingCancellable {
        val owner = ownerId
        val now = clock.millis()
        val id = ids.newId()
        val folio = newCase.folio
        if (folio != null && dao.countFolio(owner, folio, "") > 0) {
            throw ValidationException("folio", "Ya tienes un expediente con ese folio.")
        }
        val entity = CaseEntity(
            id = id, ownerId = owner, folio = folio ?: localFolio(owner, now),
            title = newCase.title, description = newCase.description,
            status = CaseStatus.OPEN, openedAt = now, closedAt = null,
            latitude = newCase.location?.latitude, longitude = newCase.location?.longitude,
            accuracy = newCase.location?.accuracy,
            syncState = SyncState.PENDING, syncError = null, createdAt = now,
        )
        dao.insert(entity)
        dao.observeRowOnce(id, owner)
    }

    override suspend fun closeCase(caseId: String): Result<Case> {
        val owner = runCatching { ownerId }.getOrElse { return Result.failure(it) }
        val local = dao.find(caseId, owner)
            ?: return Result.failure(ValidationException("case", "El expediente no existe."))
        val remote = apiCaller.call { api.close(caseId, CloseCaseRequest(Iso.format(clock.millis()))) }
        return remote.mapCatching { dto ->
            dao.update(local.copy(status = CaseStatus.CLOSED, closedAt = dto.closedAt?.let(Iso::parse) ?: clock.millis()))
            dao.observeRowOnce(caseId, owner)
        }
    }

    /** Folio local provisional PF-yyyyMMdd-XXXX; el servidor puede reemplazarlo al sincronizar si choca. */
    private suspend fun localFolio(owner: String, now: Long): String {
        val date = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(clock.zone).format(Instant.ofEpochMilli(now))
        repeat(10) {
            val folio = "PF-$date-${ids.newId().replace("-", "").take(4).uppercase()}"
            if (dao.countFolio(owner, folio, "") == 0) return folio
        }
        return "PF-$date-${ids.newId().replace("-", "").take(8).uppercase()}"
    }

    private fun String.escapeLike(): String = replace("\\", "").replace("%", "").replace("_", "")
}

private suspend fun CaseDao.observeRowOnce(id: String, owner: String): Case =
    observeRow(id, owner).first().let { requireNotNull(it) { "Expediente no encontrado" }.toDomain() }
