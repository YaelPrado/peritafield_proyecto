package com.personal.peritafield.features

import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.contact.domain.repositories.ContactRepository
import com.personal.peritafield.features.team.domain.entities.InvitePreview
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.NewInvitation
import com.personal.peritafield.features.team.domain.entities.Team
import com.personal.peritafield.features.team.domain.entities.TeamMember
import com.personal.peritafield.features.team.domain.repositories.TeamRepository

fun aMember(id: String, role: UserRole = UserRole.EXPERT, name: String = "Miembro $id") =
    TeamMember(id, name, "$id@correo.com", role, joinedAt = 0L)

fun anInvitation(
    id: String = "i1",
    role: UserRole = UserRole.EXPERT,
    maxUses: Int = 5,
    used: Int = 0,
    expiresAt: Long = 1_000_000L,
    revoked: Boolean = false,
) = Invitation(id, "PF-7K3M-9QX2", role, maxUses, used, expiresAt, revoked)

class FakeTeamRepository : TeamRepository {
    var team: Result<Team> = Result.success(Team("t1", "Zona Norte", listOf(aMember("sup", UserRole.SUPERVISOR)), emptyList()))
    var preview: Result<InvitePreview> = Result.success(InvitePreview("Zona Norte", UserRole.EXPERT))
    var created: NewInvitation? = null
    var revoked: String? = null
    var removed: String? = null
    var previewCalls = 0
    var teamCalls = 0

    override suspend fun getMyTeam(): Result<Team> { teamCalls++; return team }
    override suspend fun createInvitation(invitation: NewInvitation): Result<Invitation> {
        created = invitation
        return Result.success(anInvitation(role = invitation.role, maxUses = invitation.maxUses))
    }
    override suspend fun revokeInvitation(invitationId: String): Result<Unit> { revoked = invitationId; return Result.success(Unit) }
    override suspend fun removeMember(memberId: String): Result<Unit> { removed = memberId; return Result.success(Unit) }
    override suspend fun previewInvite(code: String): Result<InvitePreview> { previewCalls++; return preview }
}

class FakeContactRepository : ContactRepository {
    /** Lo último que se envió. */
    data class Sent(val subject: String?, val message: String, val name: String?, val email: String?)

    var sent: Sent? = null
    var result: Result<Unit> = Result.success(Unit)

    override suspend fun send(
        subject: String?,
        message: String,
        name: String?,
        email: String?,
    ): Result<Unit> {
        sent = Sent(subject, message, name, email)
        return result
    }
}
