package com.personal.peritafield.features.team.domain.usescases

import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import com.personal.peritafield.features.team.domain.InviteCode
import com.personal.peritafield.features.team.domain.entities.InvitePreview
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.InvitationOptions
import com.personal.peritafield.features.team.domain.entities.NewInvitation
import com.personal.peritafield.features.team.domain.entities.Team
import com.personal.peritafield.features.team.domain.repositories.TeamRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

private fun <T> invalid(field: String, message: String) = Result.failure<T>(ValidationException(field, message))

class GetMyTeamUseCase @Inject constructor(private val repository: TeamRepository) {
    suspend operator fun invoke(): Result<Team> = repository.getMyTeam()
}

/** Solo se invita a peritos y analistas: el supervisor es quien crea el equipo, no se invita. */
class CreateInvitationUseCase @Inject constructor(private val repository: TeamRepository) {
    suspend operator fun invoke(role: UserRole, validDays: Int, maxUses: Int): Result<Invitation> {
        if (role == UserRole.SUPERVISOR) return invalid("role", "Solo puedes invitar peritos y analistas.")
        if (validDays !in InvitationOptions.validDays) return invalid("validDays", "Elige una vigencia válida.")
        if (maxUses !in InvitationOptions.maxUses) return invalid("maxUses", "Elige un número de usos válido.")
        return repository.createInvitation(NewInvitation(role, validDays, maxUses))
    }
}

class RevokeInvitationUseCase @Inject constructor(private val repository: TeamRepository) {
    suspend operator fun invoke(invitationId: String): Result<Unit> = repository.revokeInvitation(invitationId)
}

/** El supervisor no puede quitarse a sí mismo: el equipo quedaría sin dueño. */
class RemoveMemberUseCase @Inject constructor(
    private val repository: TeamRepository,
    private val session: ObserveSessionUseCase,
) {
    suspend operator fun invoke(memberId: String): Result<Unit> {
        if (session().first()?.id == memberId) return invalid("member", "No puedes quitarte a ti mismo del equipo.")
        return repository.removeMember(memberId)
    }
}

class PreviewInviteUseCase @Inject constructor(private val repository: TeamRepository) {
    suspend operator fun invoke(rawCode: String): Result<InvitePreview> {
        val code = InviteCode.normalize(rawCode) ?: return invalid("inviteCode", "Escribe el código completo de tu invitación.")
        return repository.previewInvite(code)
    }
}
