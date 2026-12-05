package com.personal.peritafield.features.auth.domain.usescases

import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.mapFailure
import com.personal.peritafield.features.auth.domain.entities.Enrollment
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.repositories.AuthRepository
import com.personal.peritafield.features.notifications.domain.usescases.UnregisterDeviceUseCase
import com.personal.peritafield.features.team.domain.InviteCode
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
const val MIN_PASSWORD_LENGTH = 8

class ObserveSessionUseCase @Inject constructor(private val repository: AuthRepository) {
    operator fun invoke(): Flow<User?> = repository.currentUser
}

class LoginUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<User> {
        val cleanEmail = email.trim()
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            return Result.failure(ValidationException("email", "Escribe un correo válido."))
        }
        if (password.isEmpty()) {
            return Result.failure(ValidationException("password", "Escribe tu contraseña."))
        }
        return repository.login(cleanEmail, password)
    }
}

const val TEAM_NAME_MIN = 3
const val TEAM_NAME_MAX = 80

/**
 * Registro. Nadie elige su rol: crear un equipo te hace supervisor; unirte con un código te da el rol del código.
 * El código se normaliza (mayúsculas, con o sin "PF-") antes de enviarlo.
 */
class RegisterUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(
        name: String,
        email: String,
        password: String,
        confirmation: String,
        enrollment: Enrollment,
    ): Result<User> {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.isEmpty()) return fail("name", "Escribe tu nombre.")
        if (cleanName.length > 80) return fail("name", "El nombre admite máximo 80 caracteres.")
        if (!EMAIL_REGEX.matches(cleanEmail)) return fail("email", "Escribe un correo válido.")
        if (password.length < MIN_PASSWORD_LENGTH) {
            return fail("password", "La contraseña debe tener al menos $MIN_PASSWORD_LENGTH caracteres.")
        }
        if (password != confirmation) return fail("confirmation", "Las contraseñas no coinciden.")
        val cleanEnrollment = when (enrollment) {
            is Enrollment.CreateTeam -> {
                val team = enrollment.teamName.trim()
                if (team.length < TEAM_NAME_MIN) return fail("teamName", "El nombre del equipo necesita al menos $TEAM_NAME_MIN caracteres.")
                if (team.length > TEAM_NAME_MAX) return fail("teamName", "El nombre del equipo admite máximo $TEAM_NAME_MAX caracteres.")
                Enrollment.CreateTeam(team)
            }
            is Enrollment.JoinTeam -> {
                val code = InviteCode.normalize(enrollment.inviteCode)
                    ?: return fail("inviteCode", "Escribe el código completo de tu invitación.")
                Enrollment.JoinTeam(code)
            }
        }
        return repository.register(cleanName, cleanEmail, password, cleanEnrollment)
    }

    private fun fail(field: String, message: String) = Result.failure<User>(ValidationException(field, message))
}

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository,
    private val unregisterDevice: UnregisterDeviceUseCase,
) {
    suspend operator fun invoke() {
        unregisterDevice()   // primero: necesita la sesión vigente; si falla, no impide salir
        repository.logout()
    }
}
