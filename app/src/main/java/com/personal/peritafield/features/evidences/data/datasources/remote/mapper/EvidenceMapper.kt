package com.personal.peritafield.features.evidences.data.datasources.remote.mapper

import com.personal.peritafield.core.common.Iso
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.database.EvidenceEntity
import com.personal.peritafield.core.database.EvidenceWithPhotosRelation
import com.personal.peritafield.core.database.PhotoEntity
import com.personal.peritafield.features.evidences.data.datasources.remote.models.EvidenceDto
import java.io.File
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

/** Evidencia bajada del servidor → filas de Room (sin archivos locales; las fotos se piden por URL). */
fun EvidenceDto.toEntities(): Pair<EvidenceEntity, List<PhotoEntity>> {
    val entity = EvidenceEntity(
        id = id, caseId = caseId, capturedAt = Iso.parse(capturedAt),
        latitude = latitude, longitude = longitude, accuracy = accuracy?.toFloat(), heading = heading?.toFloat(),
        description = description,
        audioLocalPath = null, audioRemoteUrl = audio?.url,
        audioDurationMs = audioDurationMs ?: 0, audioSha256 = audio?.sha256,
        syncState = SyncState.SYNCED, syncError = null,
    )
    val photoRows = photos.mapIndexed { index, f ->
        PhotoEntity(
            id = f.id, evidenceId = id, localPath = null, remoteUrl = f.url,
            mimeType = f.mimeType, sizeBytes = f.sizeBytes, sha256 = f.sha256, position = index,
        )
    }
    return entity to photoRows
}

private fun text(name: String, value: String) = MultipartBody.Part.createFormData(name, value)

private fun File.mime(): String = if (extension.equals("m4a", true)) "audio/mp4" else "image/jpeg"

/** Arma el multipart que espera POST /cases/:id/evidences, con las huellas SHA-256 de cada archivo. */
fun EvidenceWithPhotosRelation.toMultipart(photoHashes: List<String>, audioHash: String?): List<MultipartBody.Part> {
    val e = evidence
    val parts = mutableListOf<MultipartBody.Part>()
    parts += text("id", e.id)
    parts += text("capturedAt", Iso.format(e.capturedAt))
    e.latitude?.let { parts += text("latitude", it.toString()) }
    e.longitude?.let { parts += text("longitude", it.toString()) }
    e.accuracy?.let { parts += text("accuracy", it.toString()) }
    e.heading?.let { parts += text("heading", it.toString()) }
    e.description?.let { parts += text("description", it) }
    e.audioLocalPath?.let { parts += text("audioDurationMs", e.audioDurationMs.toString()) }
    photos.sortedBy { it.position }.forEachIndexed { index, photo ->
        val file = File(requireNotNull(photo.localPath))
        parts += MultipartBody.Part.createFormData("photos", file.name, file.asRequestBody(photo.mimeType.toMediaType()))
        parts += text("photosSha256", photoHashes[index])
    }
    e.audioLocalPath?.let { path ->
        val file = File(path)
        parts += MultipartBody.Part.createFormData("audio", file.name, file.asRequestBody(file.mime().toMediaType()))
        audioHash?.let { parts += text("audioSha256", it) }
    }
    return parts
}
