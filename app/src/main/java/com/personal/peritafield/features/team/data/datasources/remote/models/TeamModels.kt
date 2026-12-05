package com.personal.peritafield.features.team.data.datasources.remote.models

import kotlinx.serialization.Serializable

@Serializable
data class MemberDto(val id: String, val name: String, val email: String, val role: String, val joinedAt: String)

@Serializable
data class InvitationDto(
    val id: String,
    val code: String,
    val role: String,
    val maxUses: Int,
    val usedCount: Int = 0,
    val expiresAt: String,
    val revokedAt: String? = null,
)

@Serializable
data class TeamDto(
    val id: String,
    val name: String,
    val members: List<MemberDto> = emptyList(),
    val invitations: List<InvitationDto> = emptyList(),
)

@Serializable data class NewInvitationRequest(val role: String, val validDays: Int, val maxUses: Int)

@Serializable data class InvitePreviewDto(val teamName: String, val role: String)
