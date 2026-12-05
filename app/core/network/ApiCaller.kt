package com.personal.peritafield.core.network

import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException

@Serializable
private data class ApiErrorBody(val error: ApiErrorDetail? = null)

@Serializable
private data class ApiErrorDetail(val code: String = "UNKNOWN", val message: String = "")

/** Ejecuta una llamada de Retrofit y traduce los fallos a ApiException / NoConnectionException. */
class ApiCaller @Inject constructor(private val json: Json) {

    suspend fun <T> call(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.failure(e.toApiException())
        } catch (e: IOException) {
            Result.failure(NoConnectionException())
        } catch (e: Throwable) {
            Result.failure(e)
        }

    private fun HttpException.toApiException(): ApiException {
        val detail = runCatching {
            response()?.errorBody()?.string()?.let { json.decodeFromString<ApiErrorBody>(it).error }
        }.getOrNull()
        val code = detail?.code ?: "HTTP_${code()}"
        return ApiException(
            code = code,
            // Texto en español de la guía de pantallas; si el código no está en la tabla, el mensaje del servidor.
            message = ApiMessages.forCode(code)
                ?: detail?.message?.takeIf { it.isNotBlank() }
                ?: "El servidor respondió con un error (${code()}).",
            httpStatus = code(),
        )
    }
}
