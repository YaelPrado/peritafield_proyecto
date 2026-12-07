package com.personal.peritafield.core.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.personal.peritafield.core.common.SyncState
import kotlinx.coroutines.flow.Flow

/** Expediente + conteos calculados con subconsultas osea (no se guardan, para que no se desfasen). */
data class CaseRow(
    @Embedded val case: CaseEntity,
    val evidenceCount: Int,
    val photoCount: Int,
    val audioCount: Int,
)

data class EvidenceWithPhotosRelation(
    @Embedded val evidence: EvidenceEntity,
    @Relation(parentColumn = "id", entityColumn = "evidenceId")
    val photos: List<PhotoEntity>,
)

private const val CASE_ROW_SELECT = """
    SELECT c.*,
        (SELECT COUNT(*) FROM evidences e WHERE e.caseId = c.id) AS evidenceCount,
        (SELECT COUNT(*) FROM evidence_photos p JOIN evidences e ON e.id = p.evidenceId WHERE e.caseId = c.id) AS photoCount,
        (SELECT COUNT(*) FROM evidences e WHERE e.caseId = c.id AND (e.audioLocalPath IS NOT NULL OR e.audioRemoteUrl IS NOT NULL)) AS audioCount
    FROM cases c
"""

@Dao
interface CaseDao {
    @Query("$CASE_ROW_SELECT WHERE c.ownerId = :ownerId AND c.status IN (:statuses) AND (c.title LIKE '%' || :query || '%' OR c.folio LIKE '%' || :query || '%') ORDER BY c.openedAt DESC")
    fun observeRows(ownerId: String, statuses: List<String>, query: String): Flow<List<CaseRow>>

    @Query("$CASE_ROW_SELECT WHERE c.id = :id AND c.ownerId = :ownerId")
    fun observeRow(id: String, ownerId: String): Flow<CaseRow?>

    @Query("SELECT * FROM cases WHERE id = :id AND ownerId = :ownerId")
    suspend fun find(id: String, ownerId: String): CaseEntity?

    @Query("SELECT * FROM cases WHERE ownerId = :ownerId AND syncState IN (:states) ORDER BY createdAt")
    suspend fun withSyncState(ownerId: String, states: List<String>): List<CaseEntity>

    @Query("SELECT COUNT(*) FROM cases WHERE ownerId = :ownerId AND folio = :folio AND id != :exceptId")
    suspend fun countFolio(ownerId: String, folio: String, exceptId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CaseEntity)

    /** Insert-or-update sin borrar la fila (REPLACE borraría en cascada los indicios y fotos). */
    @Upsert
    suspend fun upsert(entity: CaseEntity)

    @Update
    suspend fun update(entity: CaseEntity)

    @Query("SELECT COUNT(*) FROM cases WHERE ownerId = :ownerId AND syncState IN (:states)")
    fun observeCount(ownerId: String, states: List<String>): Flow<Int>
}

@Dao
interface EvidenceDao {
    @Transaction
    @Query("SELECT e.* FROM evidences e JOIN cases c ON c.id = e.caseId WHERE e.caseId = :caseId AND c.ownerId = :ownerId ORDER BY e.capturedAt DESC")
    fun observeByCase(caseId: String, ownerId: String): Flow<List<EvidenceWithPhotosRelation>>

    @Transaction
    @Query("SELECT e.* FROM evidences e JOIN cases c ON c.id = e.caseId WHERE e.id = :id AND c.ownerId = :ownerId")
    fun observeOne(id: String, ownerId: String): Flow<EvidenceWithPhotosRelation?>

    @Transaction
    @Query("SELECT e.* FROM evidences e JOIN cases c ON c.id = e.caseId WHERE c.ownerId = :ownerId AND e.syncState IN (:states) ORDER BY e.capturedAt")
    suspend fun withSyncState(ownerId: String, states: List<String>): List<EvidenceWithPhotosRelation>

    @Query("SELECT id FROM evidences WHERE caseId = :caseId")
    suspend fun idsByCase(caseId: String): List<String>

    @Query("SELECT COUNT(*) FROM evidences e JOIN cases c ON c.id = e.caseId WHERE c.ownerId = :ownerId AND e.syncState IN (:states)")
    fun observeCount(ownerId: String, states: List<String>): Flow<Int>

    @Query("UPDATE evidences SET syncState = :to, syncError = NULL WHERE syncState = :from AND caseId IN (SELECT id FROM cases WHERE ownerId = :ownerId)")
    suspend fun resetState(ownerId: String, from: SyncState, to: SyncState)

    @Query("UPDATE evidences SET syncState = :state, syncError = :error WHERE id = :id")
    suspend fun setSyncState(id: String, state: SyncState, error: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: EvidenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<PhotoEntity>)

    @Update
    suspend fun update(entity: EvidenceEntity)

    @Query("UPDATE evidence_photos SET sha256 = :sha256 WHERE id = :id")
    suspend fun setPhotoHash(id: String, sha256: String)

    @Transaction
    suspend fun insertWithPhotos(evidence: EvidenceEntity, photos: List<PhotoEntity>) {
        insert(evidence)
        insertPhotos(photos)
    }
}
