package com.personal.peritafield.features.team.data.repositories

import com.personal.peritafield.core.network.ApiCaller
import com.personal.peritafield.features.team.data.datasources.remote.api.TeamApi
import com.personal.peritafield.features.team.data.datasources.remote.mapper.toDomain
import com.personal.peritafield.features.team.data.datasources.remote.models.NewInvitationRequest
import com.personal.peritafield.features.team.domain.entities.InvitePreview
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.NewInvitation
import com.personal.peritafield.features.team.domain.entities.Team
import com.personal.peritafield.features.team.domain.repositories.TeamRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TeamRepositoryImpl @Inject constructor(
    private val api: TeamApi,
    private val apiCaller: ApiCaller,
) : TeamRepository {

    override suspend fun getMyTeam(): Result<Team> =
        apiCaller.call { api.myTeam() }.mapCatching { it.toDomain() }

    override suspend fun createInvitation(invitation: NewInvitation): Result<Invitation> =
        apiCaller.call {
            api.createInvitation(NewInvitationRequest(invitation.role.name, invitation.validDays, invitation.maxUses))
        }.mapCatching { it.toDomain() }

    override suspend fun revokeInvitation(invitationId: String): Result<Unit> =
        apiCaller.call { api.revokeInvitation(invitationId) }

    override suspend fun removeMember(memberId: String): Result<Unit> =
        apiCaller.call { api.removeMember(memberId) }

    override suspend fun previewInvite(code: String): Result<InvitePreview> =
        apiCaller.call { api.previewInvite(code) }.mapCatching { it.toDomain() }
}
