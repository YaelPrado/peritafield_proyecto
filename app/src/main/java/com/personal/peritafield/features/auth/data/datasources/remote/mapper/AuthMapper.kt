package com.personal.peritafield.features.auth.data.datasources.remote.mapper

import com.personal.peritafield.core.storage.StoredSession
import com.personal.peritafield.features.auth.data.datasources.remote.models.AuthResponse
import com.personal.peritafield.features.auth.data.datasources.remote.models.UserDto
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.entities.UserRole

fun UserDto.toDomain() = User(id = id, name = name, email = email, role = UserRole.parse(role), teamName = teamName)

fun AuthResponse.toStoredSession() = StoredSession(
    userId = user.id,
    name = user.name,
    email = user.email,
    role = user.role,
    teamName = user.teamName.orEmpty(),
    accessToken = token,
    refreshToken = refreshToken,
)
