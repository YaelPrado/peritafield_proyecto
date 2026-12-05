package com.personal.peritafield.features.auth.domain.repositories

import com.personal.peritafield.features.auth.domain.entities.Enrollment
import com.personal.peritafield.features.auth.domain.entities.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    /** Usuario con sesión iniciada; null si no hay. Sobrevive al cierre de la app. */
    val currentUser: Flow<User?>

    suspend fun login(email: String, password: String): Result<User>
    /** Alta de cuenta: crea un equipo (queda como supervisor) o se une con un código (el rol lo define el código). */
    suspend fun register(name: String, email: String, password: String, enrollment: Enrollment): Result<User>

    /** Cierra la sesión en el servidor (si hay red) y siempre en el teléfono. */
    suspend fun logout()
}
