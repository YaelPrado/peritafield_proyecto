package com.personal.peritafield.core.network

/** Tokens de la sesión. Los lee el interceptor (hilo de red) y los renueva el autenticador. */
interface TokenProvider {
    fun accessToken(): String?
    fun refreshToken(): String?
    suspend fun saveTokens(accessToken: String, refreshToken: String)
    suspend fun clear()
}
