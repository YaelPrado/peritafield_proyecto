package com.personal.peritafield.features.auth.data.datasources.remote.models

import kotlinx.serialization.Serializable

@Serializable data class LoginRequest(val email: String, val password: String)
/** Crear equipo: [teamName]. Unirse: [inviteCode]. Solo uno de los dos; el servidor decide el rol. */
@Serializable data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val teamName: String? = null,
    val inviteCode: String? = null,
)
@Serializable data class LogoutRequest(val refreshToken: String? = null)

@Serializable data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String = "EXPERT",
    val teamName: String? = null,
)

@Serializable
data class AuthResponse(val token: String, val refreshToken: String, val user: UserDto)
