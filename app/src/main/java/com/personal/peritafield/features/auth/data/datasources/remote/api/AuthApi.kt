package com.personal.peritafield.features.auth.data.datasources.remote.api

import com.personal.peritafield.features.auth.data.datasources.remote.models.AuthResponse
import com.personal.peritafield.features.auth.data.datasources.remote.models.LoginRequest
import com.personal.peritafield.features.auth.data.datasources.remote.models.RegisterRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    /** Requiere sesión: el AuthInterceptor agrega el token. Responde 204. */
    @POST("auth/logout")
    suspend fun logout()
}
