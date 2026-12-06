package com.personal.peritafield.features.evidences.data.datasources.remote.api

import com.personal.peritafield.features.evidences.data.datasources.remote.models.EvidenceDto
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface EvidencesApi {
    /** Idempotente por id del indicio: repetirlo devuelve el ya guardado (200 en vez de 201). */
    @Multipart
    @POST("cases/{caseId}/evidences")
    suspend fun upload(@Path("caseId") caseId: String, @Part parts: List<MultipartBody.Part>): EvidenceDto
}
