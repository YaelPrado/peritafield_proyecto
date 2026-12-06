package com.personal.peritafield.features.evidences.data.repositories

import com.personal.peritafield.core.common.IdGenerator
import com.personal.peritafield.core.common.NotAuthenticatedException
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.database.EvidenceDao
import com.personal.peritafield.core.database.EvidenceEntity
import com.personal.peritafield.core.database.PhotoEntity
import com.personal.peritafield.core.storage.SessionStorage
import com.personal.peritafield.features.evidences.data.datasources.local.toDomain
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.entities.NewEvidence
import com.personal.peritafield.features.evidences.domain.repositories.EvidenceRepository
import java.io.File
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Singleton
class EvidenceRepositoryImpl @Inject constructor(
    private val dao: EvidenceDao,
    private val session: SessionStorage,
    private val ids: IdGenerator,
    private val clock: Clock,
) : EvidenceRepository {

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeEvidences(caseId: String): Flow<List<Evidence>> =
        session.session.flatMapLatest { s ->
            if (s == null) flowOf(emptyList())
            else dao.observeByCase(caseId, s.userId).map { list -> list.map { it.toDomain() } }
        }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeEvidence(evidenceId: String): Flow<Evidence?> =
        session.session.flatMapLatest { s ->
            if (s == null) flowOf(null) else dao.observeOne(evidenceId, s.userId).map { it?.toDomain() }
        }

    override suspend fun saveEvidence(newEvidence: NewEvidence): Result<Evidence> = runCatchingCancellable {
        val owner = session.currentUserId() ?: throw NotAuthenticatedException()
        val id = ids.newId()
        val capturedAt = clock.millis()
        val audioPath = newEvidence.audioPath
        val entity = EvidenceEntity(
            id = id, caseId = newEvidence.caseId, capturedAt = capturedAt,
            latitude = newEvidence.location?.latitude, longitude = newEvidence.location?.longitude,
            accuracy = newEvidence.location?.accuracy, heading = newEvidence.headingDegrees,
            description = newEvidence.description,
            audioLocalPath = audioPath, audioRemoteUrl = null,
            audioDurationMs = if (audioPath != null) newEvidence.audioDurationMs else 0,
            audioSha256 = null,
            syncState = SyncState.PENDING, syncError = null,
        )
        val photos = newEvidence.photoPaths.mapIndexed { index, path ->
            PhotoEntity(
                id = ids.newId(), evidenceId = id, localPath = path, remoteUrl = null,
                mimeType = "image/jpeg", sizeBytes = File(path).length(), sha256 = null, position = index,
            )
        }
        dao.insertWithPhotos(entity, photos)   // una transacción: o queda todo o no queda nada
        dao.observeOne(id, owner).first()!!.toDomain()
    }

    override suspend fun addPhotos(evidenceId: String, photoPaths: List<String>): Result<Evidence> = runCatchingCancellable {
        val owner = session.currentUserId() ?: throw NotAuthenticatedException()
        val current = dao.observeOne(evidenceId, owner).first() ?: error("Indicio no encontrado")
        val start = (current.photos.maxOfOrNull { it.position } ?: -1) + 1
        val photos = photoPaths.mapIndexed { index, path ->
            PhotoEntity(
                id = ids.newId(), evidenceId = evidenceId, localPath = path, remoteUrl = null,
                mimeType = "image/jpeg", sizeBytes = File(path).length(), sha256 = null, position = start + index,
            )
        }
        dao.insertPhotos(photos)
        dao.observeOne(evidenceId, owner).first()!!.toDomain()
    }
}
