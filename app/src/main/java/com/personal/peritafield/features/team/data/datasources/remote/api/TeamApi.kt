package com.personal.peritafield.features.team.data.datasources.remote.api

import com.personal.peritafield.features.team.data.datasources.remote.models.InvitationDto
import com.personal.peritafield.features.team.data.datasources.remote.models.InvitePreviewDto
import com.personal.peritafield.features.team.data.datasources.remote.models.NewInvitationRequest
import com.personal.peritafield.features.team.data.datasources.remote.models.TeamDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface TeamApi {
    /** Solo supervisor: su equipo con miembros e invitaciones. */
    @GET("teams/me")
    suspend fun myTeam(): TeamDto

    @POST("teams/me/invitations")
    suspend fun createInvitation(@Body body: NewInvitationRequest): InvitationDto

    @DELETE("teams/me/invitations/{id}")
    suspend fun revokeInvitation(@Path("id") id: String)

    @DELETE("teams/me/members/{id}")
    suspend fun removeMember(@Path("id") id: String)

    /** Pública: no necesita sesión. */
    @GET("invitations/{code}")
    suspend fun previewInvite(@Path("code") code: String): InvitePreviewDto
}
