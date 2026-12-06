package com.personal.peritafield.features.cases.data.datasources.remote.api

import com.personal.peritafield.features.cases.data.datasources.remote.models.CaseDetailDto
import com.personal.peritafield.features.cases.data.datasources.remote.models.CaseDto
import com.personal.peritafield.features.cases.data.datasources.remote.models.CloseCaseRequest
import com.personal.peritafield.features.cases.data.datasources.remote.models.CreateCaseRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CasesApi {
    @GET("cases")
    suspend fun list(@Query("updatedSince") updatedSince: String? = null, @Query("limit") limit: Int = 1000): List<CaseDto>

    @GET("cases/{id}")
    suspend fun get(@Path("id") id: String): CaseDetailDto

    /** Idempotente: repetir con el mismo id devuelve el expediente ya creado. */
    @POST("cases")
    suspend fun create(@Body body: CreateCaseRequest): CaseDto

    @POST("cases/{id}/close")
    suspend fun close(@Path("id") id: String, @Body body: CloseCaseRequest): CaseDto
}
