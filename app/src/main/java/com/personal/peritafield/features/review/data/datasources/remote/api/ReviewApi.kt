package com.personal.peritafield.features.review.data.datasources.remote.api

import com.personal.peritafield.features.review.data.datasources.remote.models.AnalysisRequest
import com.personal.peritafield.features.review.data.datasources.remote.models.AnalystDto
import com.personal.peritafield.features.review.data.datasources.remote.models.AssignRequest
import com.personal.peritafield.features.review.data.datasources.remote.models.ReviewCaseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de supervisor y analista. Las operaciones que cambian algo devuelven Unit a propósito:
 * el repositorio vuelve a pedir el expediente, así no depende de la forma exacta de la respuesta.
 */
interface ReviewApi {
    /** La API filtra por rol: supervisor todos, analista solo los asignados. */
    @GET("cases")
    suspend fun cases(@Query("limit") limit: Int = 1000): List<ReviewCaseDto>

    @GET("cases/{id}")
    suspend fun case(@Path("id") id: String): ReviewCaseDto

    @GET("users")
    suspend fun users(@Query("role") role: String = "ANALYST"): List<AnalystDto>

    @POST("cases/{id}/assignments")
    suspend fun assign(@Path("id") caseId: String, @Body body: AssignRequest)

    @POST("cases/{id}/conclude")
    suspend fun conclude(@Path("id") caseId: String)

    @POST("evidences/{id}/analyses")
    suspend fun registerAnalysis(@Path("id") evidenceId: String, @Body body: AnalysisRequest)

    @POST("cases/{id}/deliver")
    suspend fun deliver(@Path("id") caseId: String)
}
