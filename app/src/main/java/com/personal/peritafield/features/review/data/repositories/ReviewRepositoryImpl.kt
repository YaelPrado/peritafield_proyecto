package com.personal.peritafield.features.review.data.repositories

import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.di.IoDispatcher
import com.personal.peritafield.core.network.ApiCaller
import com.personal.peritafield.core.network.ApiException
import com.personal.peritafield.core.network.ApiUrls
import com.personal.peritafield.core.network.NoConnectionException
import com.personal.peritafield.core.storage.FileHasher
import com.personal.peritafield.features.review.data.datasources.remote.api.ReviewApi
import com.personal.peritafield.features.review.data.datasources.remote.mapper.toAnalyst
import com.personal.peritafield.features.review.data.datasources.remote.mapper.toDomain
import com.personal.peritafield.features.review.data.datasources.remote.models.AnalysisRequest
import com.personal.peritafield.features.review.data.datasources.remote.models.AssignRequest
import com.personal.peritafield.features.review.domain.entities.Analysis
import com.personal.peritafield.features.review.domain.entities.Analyst
import com.personal.peritafield.features.review.domain.entities.IntegrityResult
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.repositories.ReviewRepository
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class ReviewRepositoryImpl @Inject constructor(
    private val api: ReviewApi,
    private val apiCaller: ApiCaller,
    private val client: OkHttpClient,
    private val hasher: FileHasher,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ReviewRepository {

    override suspend fun listCases(): Result<List<ReviewCase>> =
        apiCaller.call { api.cases() }.mapCatching { list -> list.map { it.toDomain() } }

    override suspend fun getCase(caseId: String): Result<ReviewCase> =
        apiCaller.call { api.case(caseId) }.mapCatching { it.toDomain() }

    override suspend fun listAnalysts(): Result<List<Analyst>> =
        apiCaller.call { api.users("ANALYST") }.mapCatching { list -> list.map { it.toAnalyst() } }

    override suspend fun assignAnalyst(caseId: String, analystId: String): Result<ReviewCase> =
        apiCaller.call { api.assign(caseId, AssignRequest(analystId)) }.thenReload(caseId)

    override suspend fun concludeCase(caseId: String): Result<ReviewCase> =
        apiCaller.call { api.conclude(caseId) }.thenReload(caseId)

    override suspend fun deliverResults(caseId: String): Result<ReviewCase> =
        apiCaller.call { api.deliver(caseId) }.thenReload(caseId)

    override suspend fun registerAnalysis(
        caseId: String, evidenceId: String, type: String, conclusions: String,
    ): Result<Analysis> {
        val posted = apiCaller.call { api.registerAnalysis(evidenceId, AnalysisRequest(type, conclusions)) }
        if (posted.isFailure) return Result.failure(posted.exceptionOrNull()!!)
        // La API no necesita devolver el resultado: se relee el expediente y se toma el último del indicio.
        return getCase(caseId).mapCatching { case ->
            case.evidences.first { it.id == evidenceId }.analyses.maxByOrNull { it.createdAt }
                ?: error("El servidor no devolvió el resultado registrado.")
        }
    }

    override suspend fun verifyFile(remoteUrl: String, expectedSha256: String): Result<IntegrityResult> =
        runCatchingCancellable {
            withContext(io) {
                val tmp = File.createTempFile("verify", ".bin")
                try {
                    val request = Request.Builder().url(ApiUrls.absolute(remoteUrl)).build()
                    try {
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                throw ApiException("HTTP_${response.code}", "No se pudo descargar el archivo (${response.code}).", response.code)
                            }
                            tmp.outputStream().use { out -> response.body!!.byteStream().copyTo(out) }
                        }
                    } catch (e: IOException) {
                        throw NoConnectionException()
                    }
                    IntegrityResult(expectedSha256 = expectedSha256, actualSha256 = hasher.sha256(tmp))
                } finally {
                    tmp.delete()
                }
            }
        }

    private suspend fun Result<Unit>.thenReload(caseId: String): Result<ReviewCase> =
        if (isSuccess) getCase(caseId) else Result.failure(exceptionOrNull()!!)
}
