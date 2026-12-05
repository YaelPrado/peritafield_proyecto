package com.personal.peritafield.features.auth.domain.entities

/** Cómo entra una persona nueva: nadie elige su rol, lo define el camino. */
sealed interface Enrollment {
    /** Crea un equipo nuevo; quien lo crea queda como supervisor. */
    data class CreateTeam(val teamName: String) : Enrollment

    /** Se une a un equipo con un código de invitación; el rol (perito o analista) viene en el código. */
    data class JoinTeam(val inviteCode: String) : Enrollment
}
