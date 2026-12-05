package com.personal.peritafield.features.team.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.navigation.NavArgs
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.InvitationOptions
import com.personal.peritafield.features.team.domain.usescases.CreateInvitationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InviteUiState(
    /** Solo EXPERT o ANALYST. */
    val role: UserRole = UserRole.EXPERT,
    val validDays: Int = InvitationOptions.DEFAULT_DAYS,
    val maxUses: Int = InvitationOptions.DEFAULT_USES,
    val isCreating: Boolean = false,
    /** Código ya generado: la pantalla muestra el código con copiar y compartir. */
    val created: Invitation? = null,
    val error: String? = null,
)

/** Genera un código de invitación. El rol puede venir preseleccionado en el argumento `role` de la ruta. */
@HiltViewModel
class InviteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val createInvitation: CreateInvitationUseCase,
) : ViewModel() {

    private val preselected: UserRole? =
        savedStateHandle.get<String>(NavArgs.ROLE)?.takeIf { it.isNotBlank() }?.let { UserRole.parse(it) }
            ?.takeIf { it != UserRole.SUPERVISOR }

    private val _state = MutableStateFlow(InviteUiState(role = preselected ?: UserRole.EXPERT))
    val state: StateFlow<InviteUiState> = _state.asStateFlow()

    fun selectRole(role: UserRole) { if (role != UserRole.SUPERVISOR) _state.update { it.copy(role = role) } }
    fun selectValidDays(days: Int) = _state.update { it.copy(validDays = days) }
    fun selectMaxUses(uses: Int) = _state.update { it.copy(maxUses = uses) }

    fun generate() {
        val s = _state.value
        if (s.isCreating) return
        _state.update { it.copy(isCreating = true, error = null) }
        viewModelScope.launch {
            createInvitation(s.role, s.validDays, s.maxUses).onSuccess { invitation ->
                _state.update { it.copy(isCreating = false, created = invitation) }
            }.onFailure { e ->
                _state.update { it.copy(isCreating = false, error = if (e is ValidationException) e.message else e.userMessage()) }
            }
        }
    }

    /** Vuelve al formulario para generar otro código. */
    fun another() = _state.update { it.copy(created = null, error = null) }

    fun errorShown() = _state.update { it.copy(error = null) }
}
