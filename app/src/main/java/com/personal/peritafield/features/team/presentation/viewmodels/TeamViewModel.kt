package com.personal.peritafield.features.team.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.InvitationStatus
import com.personal.peritafield.features.team.domain.entities.Team
import com.personal.peritafield.features.team.domain.entities.TeamMember
import com.personal.peritafield.features.team.domain.usescases.GetMyTeamUseCase
import com.personal.peritafield.features.team.domain.usescases.RemoveMemberUseCase
import com.personal.peritafield.features.team.domain.usescases.RevokeInvitationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TeamUiState(
    val team: Team? = null,
    /** Id del usuario con sesión (para marcar "Tú · Supervisor"). */
    val myUserId: String? = null,
    /** Instante con el que se calcularon los estados de las invitaciones. */
    val now: Long = 0,
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    /** Diálogos de confirmación abiertos. */
    val memberToRemove: TeamMember? = null,
    val invitationToRevoke: Invitation? = null,
    /** Mensaje de una sola vez (la pantalla lo muestra y llama [messageShown]). */
    val message: String? = null,
    /** Error al cargar el equipo (pantalla de error con reintentar). */
    val error: String? = null,
) {
    private val members get() = team?.members.orEmpty()
    val experts: List<TeamMember> get() = members.filter { it.role.name == "EXPERT" }
    val analysts: List<TeamMember> get() = members.filter { it.role.name == "ANALYST" }
    val supervisors: List<TeamMember> get() = members.filter { it.role.name == "SUPERVISOR" }

    /** Solo el supervisor en el equipo: se muestra el estado "Aún eres el único miembro". */
    val isAlone: Boolean get() = team != null && members.size <= 1

    val activeInvitations: List<Invitation>
        get() = team?.invitations.orEmpty().filter { it.statusAt(now) == InvitationStatus.ACTIVE }
    val inactiveInvitations: List<Invitation>
        get() = team?.invitations.orEmpty().filter { it.statusAt(now) != InvitationStatus.ACTIVE }
}

/** Mi equipo (supervisor): miembros, invitaciones activas, quitar miembro y revocar código. */
@HiltViewModel
class TeamViewModel @Inject constructor(
    private val getTeam: GetMyTeamUseCase,
    private val removeMember: RemoveMemberUseCase,
    private val revokeInvitation: RevokeInvitationUseCase,
    private val session: ObserveSessionUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(TeamUiState())
    val state: StateFlow<TeamUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val userId = session().first()?.id
            getTeam().onSuccess { team ->
                _state.update { it.copy(team = team, myUserId = userId, now = clock.millis(), isLoading = false) }
            }.onFailure { e ->
                _state.update { it.copy(isLoading = false, error = e.userMessage()) }
            }
        }
    }

    // ---- quitar miembro ----
    fun requestRemove(member: TeamMember) = _state.update { it.copy(memberToRemove = member) }
    fun cancelRemove() = _state.update { it.copy(memberToRemove = null) }

    fun confirmRemove() {
        val member = _state.value.memberToRemove ?: return
        if (_state.value.isWorking) return
        _state.update { it.copy(memberToRemove = null, isWorking = true) }
        viewModelScope.launch {
            removeMember(member.id).onSuccess {
                _state.update { it.copy(isWorking = false, message = "${member.name} ya no forma parte del equipo.") }
                load()
            }.onFailure { e -> _state.update { it.copy(isWorking = false, message = e.userMessage()) } }
        }
    }

    // ---- revocar código ----
    fun requestRevoke(invitation: Invitation) = _state.update { it.copy(invitationToRevoke = invitation) }
    fun cancelRevoke() = _state.update { it.copy(invitationToRevoke = null) }

    fun confirmRevoke() {
        val invitation = _state.value.invitationToRevoke ?: return
        if (_state.value.isWorking) return
        _state.update { it.copy(invitationToRevoke = null, isWorking = true) }
        viewModelScope.launch {
            revokeInvitation(invitation.id).onSuccess {
                _state.update { it.copy(isWorking = false, message = "Código revocado. Ya no funciona.") }
                load()
            }.onFailure { e -> _state.update { it.copy(isWorking = false, message = e.userMessage()) } }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }
}
