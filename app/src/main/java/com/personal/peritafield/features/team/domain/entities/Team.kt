package com.personal.peritafield.features.team.domain.entities

import com.personal.peritafield.features.auth.domain.entities.UserRole

data class TeamMember(
    val id: String,
    val name: String,
    val email: String,
    val role: UserRole,
    val joinedAt: Long,
)

enum class InvitationStatus { ACTIVE, EXPIRED, REVOKED, EXHAUSTED }

/** Código que genera el supervisor. Trae el rol, una vigencia y un máximo de usos. Las fechas son epoch en ms. */
data class Invitation(
    val id: String,
    val code: String,
    val role: UserRole,
    val maxUses: Int,
    val usedCount: Int,
    val expiresAt: Long,
    val revoked: Boolean,
) {
    fun statusAt(now: Long): InvitationStatus = when {
        revoked -> InvitationStatus.REVOKED
        usedCount >= maxUses -> InvitationStatus.EXHAUSTED
        now >= expiresAt -> InvitationStatus.EXPIRED
        else -> InvitationStatus.ACTIVE
    }
}

data class Team(
    val id: String,
    val name: String,
    val members: List<TeamMember>,
    val invitations: List<Invitation>,
)

/** Lo que se ve al escribir un código, antes de crear la cuenta. */
data class InvitePreview(val teamName: String, val role: UserRole)

data class NewInvitation(val role: UserRole, val validDays: Int, val maxUses: Int)

/** Opciones que ofrece la pantalla de invitar (valores que acepta la API). */
object InvitationOptions {
    val validDays = listOf(1, 7, 30)
    val maxUses = listOf(1, 5, 10)
    const val DEFAULT_DAYS = 7
    const val DEFAULT_USES = 5
}
