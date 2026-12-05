package com.personal.peritafield.features.team.data.datasources.remote.mapper

import com.personal.peritafield.core.common.Iso
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.team.data.datasources.remote.models.InvitationDto
import com.personal.peritafield.features.team.data.datasources.remote.models.InvitePreviewDto
import com.personal.peritafield.features.team.data.datasources.remote.models.MemberDto
import com.personal.peritafield.features.team.data.datasources.remote.models.TeamDto
import com.personal.peritafield.features.team.domain.entities.InvitePreview
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.Team
import com.personal.peritafield.features.team.domain.entities.TeamMember

fun MemberDto.toDomain() = TeamMember(id, name, email, UserRole.parse(role), Iso.parse(joinedAt))

fun InvitationDto.toDomain() = Invitation(
    id = id,
    code = code,
    role = UserRole.parse(role),
    maxUses = maxUses,
    usedCount = usedCount,
    expiresAt = Iso.parse(expiresAt),
    revoked = revokedAt != null,
)

fun TeamDto.toDomain() = Team(
    id = id,
    name = name,
    members = members.map { it.toDomain() }.sortedWith(compareBy({ it.role.ordinal }, { it.name })),
    invitations = invitations.map { it.toDomain() }.sortedByDescending { it.expiresAt },
)

fun InvitePreviewDto.toDomain() = InvitePreview(teamName, UserRole.parse(role))
