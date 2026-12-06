package com.personal.peritafield.features.sync.data.repositories

import com.personal.peritafield.core.common.Iso
import com.personal.peritafield.core.common.NotAuthenticatedException
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.database.CaseDao
import com.personal.peritafield.core.database.CaseEntity
import com.personal.peritafield.core.database.EvidenceWithPhotosRelation
import com.personal.peritafield.features.cases.data.datasources.remote.models.CaseDto
import com.personal.peritafield.core.database.EvidenceDao
import com.personal.peritafield.core.network.ApiCaller
import com.personal.peritafield.core.network.ApiException
import com.personal.peritafield.core.network.NoConnectionException
import com.personal.peritafield.core.storage.FileHasher
import com.personal.peritafield.core.storage.SessionStorage
import com.personal.peritafield.features.cases.data.datasources.remote.api.CasesApi
import com.personal.peritafield.features.cases.data.datasources.remote.mapper.toEntity
import com.personal.peritafield.features.cases.data.datasources.remote.mapper.toRequest
import com.personal.peritafield.features.evidences.data.datasources.remote.api.EvidencesApi
import com.personal.peritafield.features.evidences.data.datasources.remote.mapper.toEntities
import com.personal.peritafield.features.evidences.data.datasources.remote.mapper.toMultipart
import com.personal.peritafield.features.sync.data.datasources.local.SyncMetaStore
import com.personal.peritafield.features.sync.domain.entities.PendingSummary
import com.personal.peritafield.features.sync.domain.entities.SyncReport
import com.personal.peritafield.features.sync.domain.repositories.SyncRepository
import java.io.File
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val caseDao: CaseDao,
    private val evidenceDao: EvidenceDao,
    private val casesApi: CasesApi,
    private val evidencesApi: EvidencesApi,
    private val apiCaller: ApiCaller,
    private val session: SessionStorage,
    private val meta: SyncMetaStore,
    private val hasher: FileHasher,
    private val clock: Clock,
) : SyncRepository {

    /** Evita dos sincronizaciones a la vez (botón + WorkManager) que subirían lo mismo dos veces. */
    private val lock = Mutex()

    override suspend fun sync(): Result<SyncReport> = lock.withLock {
        runCatchingCancellable {
            val owner = session.currentUserId() ?: throw NotAuthenticatedException()
            withContext(Dispatchers.IO) { run(owner) }
        }
    }

    private suspend fun run(owner: String): SyncReport {
        var report = SyncReport()
        val toUpload = listOf(SyncState.PENDING.name)

        // 1) Expedientes pendientes
        for (case in caseDao.withSyncState(owner, toUpload)) {
            val result = createOnServer(case)
            result.onSuccess { dto ->
                caseDao.update(case.copy(folio = dto.folio, syncState = SyncState.SYNCED, syncError = null))
                report = report.copy(casesUploaded = report.casesUploaded + 1)
            }.onFailure { e ->
                if (e is NoConnectionException) return report.copy(stoppedOffline = true)
                caseDao.update(case.copy(syncState = SyncState.FAILED, syncError = e.message))
                report = report.copy(failed = report.failed + 1)
            }
        }

        // 2) Indicios pendientes (solo de expedientes ya subidos)
        for (item in evidenceDao.withSyncState(owner, toUpload)) {
            val parent = caseDao.find(item.evidence.caseId, owner)
            if (parent == null || parent.syncState != SyncState.SYNCED) continue   // espera a su expediente
            val outcome = uploadEvidence(item)
            outcome.onSuccess {
                evidenceDao.setSyncState(item.evidence.id, SyncState.SYNCED, null)
                report = report.copy(evidencesUploaded = report.evidencesUploaded + 1)
            }.onFailure { e ->
                if (e is NoConnectionException) return report.copy(stoppedOffline = true)
                evidenceDao.setSyncState(item.evidence.id, SyncState.FAILED, e.message)
                report = report.copy(failed = report.failed + 1)
            }
        }

        // 3) Bajar cambios del servidor (otro teléfono, otra sesión)
        return pull(owner, report)
    }

    /** Si el folio local ya existe en el servidor, se le pide uno nuevo (el servidor lo asigna). */
    private suspend fun createOnServer(case: CaseEntity): Result<CaseDto> {
        val first = apiCaller.call { casesApi.create(case.toRequest(sendFolio = true)) }
        val error = first.exceptionOrNull()
        if (error is ApiException && error.code == "FOLIO_IN_USE") {
            return apiCaller.call { casesApi.create(case.toRequest(sendFolio = false)) }
        }
        return first
    }

    private suspend fun uploadEvidence(item: EvidenceWithPhotosRelation): Result<Unit> {
        val photos = item.photos.sortedBy { it.position }
        val files = photos.map { it.localPath?.let { path -> File(path) } } + listOfNotNull(item.evidence.audioLocalPath?.let { path -> File(path) })
        if (files.any { it == null || !it.exists() }) {
            return Result.failure(IllegalStateException("Falta un archivo de la evidencia en el teléfono."))
        }
        val photoHashes = photos.map { hasher.sha256(File(it.localPath!!)) }
        val audioHash = item.evidence.audioLocalPath?.let { hasher.sha256(File(it)) }
        val parts = item.toMultipart(photoHashes, audioHash)
        return apiCaller.call { evidencesApi.upload(item.evidence.caseId, parts) }.map {
            // Se conservan las huellas calculadas: sirven como prueba de integridad en el teléfono.
            photos.forEachIndexed { i, p -> evidenceDao.setPhotoHash(p.id, photoHashes[i]) }
        }
    }

    private suspend fun pull(owner: String, base: SyncReport): SyncReport {
        var report = base
        val startedAt = clock.millis()
        val since = meta.lastPull(owner)?.let { Iso.format(it - CLOCK_SKEW_MS) }
        val list = apiCaller.call { casesApi.list(updatedSince = since) }
        val remote = list.getOrElse { e ->
            return if (e is NoConnectionException) report.copy(stoppedOffline = true) else throw e
        }
        for (dto in remote) {
            val local = caseDao.find(dto.id, owner)
            if (local != null && local.syncState != SyncState.SYNCED) continue   // lo local sin subir manda
            val detail = apiCaller.call { casesApi.get(dto.id) }.getOrElse { e ->
                return if (e is NoConnectionException) report.copy(stoppedOffline = true) else throw e
            }
            caseDao.upsert(detail.toEntity(owner, local?.createdAt ?: startedAt))
            if (local == null) report = report.copy(casesDownloaded = report.casesDownloaded + 1)
            val known = evidenceDao.idsByCase(detail.id).toSet()
            for (evidence in detail.evidences.filter { it.id !in known }) {
                val (entity, photos) = evidence.toEntities()
                evidenceDao.insertWithPhotos(entity, photos)
                report = report.copy(evidencesDownloaded = report.evidencesDownloaded + 1)
            }
        }
        meta.setLastPull(owner, startedAt)
        return report
    }

    override suspend fun retryFailed() {
        val owner = session.currentUserId() ?: return
        caseDao.withSyncState(owner, listOf(SyncState.FAILED.name))
            .forEach { caseDao.update(it.copy(syncState = SyncState.PENDING, syncError = null)) }
        evidenceDao.resetState(owner, SyncState.FAILED, SyncState.PENDING)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observePending(): Flow<PendingSummary> =
        session.session.flatMapLatest { s ->
            if (s == null) {
                flowOf(PendingSummary(0, 0))
            } else {
                val pending = listOf(SyncState.PENDING.name)
                val failed = listOf(SyncState.FAILED.name)
                combine(
                    caseDao.observeCount(s.userId, pending), evidenceDao.observeCount(s.userId, pending),
                    caseDao.observeCount(s.userId, failed), evidenceDao.observeCount(s.userId, failed),
                ) { pc, pe, fc, fe -> PendingSummary(pending = pc + pe, failed = fc + fe) }
            }
        }

    private companion object {
        const val CLOCK_SKEW_MS = 60_000L   // margen por diferencias de reloj entre teléfono y servidor
    }
}
