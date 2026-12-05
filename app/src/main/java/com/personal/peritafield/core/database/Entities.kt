package com.personal.peritafield.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.features.cases.domain.entities.CaseStatus

/** Los expedientes y su contenido están ligados a [ownerId] para no mezclar usuarios en el mismo teléfono. */
@Entity(tableName = "cases", indices = [Index("ownerId"), Index("openedAt")])
data class CaseEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val folio: String,
    val title: String,
    val description: String?,
    val status: CaseStatus,
    val openedAt: Long,
    val closedAt: Long?,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val syncState: SyncState,
    val syncError: String?,
    val createdAt: Long,
)

@Entity(
    tableName = "evidences",
    foreignKeys = [ForeignKey(CaseEntity::class, parentColumns = ["id"], childColumns = ["caseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("caseId"), Index("syncState")],
)
data class EvidenceEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val capturedAt: Long,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val heading: Float?,
    val description: String?,
    val audioLocalPath: String?,
    val audioRemoteUrl: String?,
    val audioDurationMs: Long,
    val audioSha256: String?,
    val syncState: SyncState,
    val syncError: String?,
)

@Entity(
    tableName = "evidence_photos",
    foreignKeys = [ForeignKey(EvidenceEntity::class, parentColumns = ["id"], childColumns = ["evidenceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("evidenceId")],
)
data class PhotoEntity(
    @PrimaryKey val id: String,
    val evidenceId: String,
    val localPath: String?,
    val remoteUrl: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String?,
    val position: Int,
)
