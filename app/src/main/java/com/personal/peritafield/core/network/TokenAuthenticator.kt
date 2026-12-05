package com.personal.peritafield.core.network

import com.personal.peritafield.BuildConfig
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route

@Serializable
private data class RefreshRequest(val refreshToken: String)

@Serializable
private data class RefreshResponse(val token: String, val refreshToken: String)

/**
 * Si la API responde 401 (token vencido), renueva la sesión con el refresh token y repite la petición.
 * Si el refresh token ya no sirve, cierra la sesión local (la app debe volver al login).
 * Usa su propio cliente sin interceptores para no caer en un ciclo.
 */
class TokenAuthenticator @Inject constructor(
    private val tokens: TokenProvider,
    private val json: Json,
) : Authenticator {

    private val refreshClient = OkHttpClient()

    override fun authenticate(route: Route?, response: Response): Request? {
        val sentHeader = response.request.header("Authorization") ?: return null   // login/registro: no aplica
        if (priorAttempts(response) >= 2) return null

        synchronized(this) {
            val sentToken = sentHeader.removePrefix("Bearer ")
            val current = tokens.accessToken()
            // Otro hilo ya renovó mientras esperábamos: solo repetir con el token nuevo.
            if (current != null && current != sentToken) return withToken(response, current)

            val refresh = tokens.refreshToken() ?: return null
            val body = json.encodeToString(RefreshRequest(refresh)).toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(BuildConfig.API_BASE_URL + "auth/refresh").post(body).build()

            val renewed = try {
                refreshClient.newCall(request).execute().use { r ->
                    when {
                        r.isSuccessful -> json.decodeFromString<RefreshResponse>(r.body!!.string())
                        r.code == 401 -> {
                            runBlocking { tokens.clear() }   // sesión terminada
                            null
                        }
                        else -> null
                    }
                }
            } catch (e: IOException) {
                null   // sin conexión: no se pierde la sesión
            } ?: return null

            runBlocking { tokens.saveTokens(renewed.token, renewed.refreshToken) }
            return withToken(response, renewed.token)
        }
    }

    private fun withToken(response: Response, token: String): Request =
        response.request.newBuilder().header("Authorization", "Bearer $token").build()

    private fun priorAttempts(response: Response): Int =
        generateSequence(response) { it.priorResponse }.count()
}
