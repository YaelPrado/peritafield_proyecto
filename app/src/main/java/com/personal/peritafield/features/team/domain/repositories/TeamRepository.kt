package com.personal.peritafield.features.team.domain.repositories

import com.personal.peritafield.features.team.domain.entities.InvitePreview
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.NewInvitation
import com.personal.peritafield.features.team.domain.entities.Team

/** Equipo del supervisor. Solo en línea. La API valida que quien llama sea el supervisor dueño del equipo. */
interface TeamRepository {
    suspend fun getMyTeam(): Result<Team>
    suspend fun createInvitation(invitation: NewInvitation): Result<Invitation>
    suspend fun revokeInvitation(invitationId: String): Result<Unit>
    suspend fun removeMember(memberId: String): Result<Unit>

    /** Pública (antes de tener cuenta): qué equipo y rol trae un código. Falla con INVITE_* si no sirve. */
    suspend fun previewInvite(code: String): Result<InvitePreview>
}
