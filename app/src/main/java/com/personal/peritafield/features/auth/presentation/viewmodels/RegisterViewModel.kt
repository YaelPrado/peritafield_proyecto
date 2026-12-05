package com.personal.peritafield.features.auth.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.network.ApiException
import com.personal.peritafield.features.auth.domain.entities.Enrollment
import com.personal.peritafield.features.auth.domain.usescases.RegisterUseCase
import com.personal.peritafield.features.team.domain.InviteCode
import com.personal.peritafield.features.team.domain.entities.InvitePreview
import com.personal.peritafield.features.team.domain.usescases.PreviewInviteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pasos del registro: elegir camino → (crear equipo) o (escribir código → datos). */
enum class RegisterStep { CHOOSE, CREATE_TEAM, JOIN_CODE, JOIN_DETAILS }

data class RegisterUiState(
    val step: RegisterStep = RegisterStep.CHOOSE,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmation: String = "",
    val teamName: String = "",
    /** Solo los 8 caracteres del código (la pantalla muestra el prefijo "PF-" fijo). */
    val inviteCode: String = "",
    /** Equipo y rol que trae el código ya verificado. */
    val preview: InvitePreview? = null,
    val isVerifyingCode: Boolean = false,
    val isLoading: Boolean = false,
    /** Campo con error (name, email, password, confirmation, teamName, inviteCode) y su mensaje. */
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
) {
    val codeIsComplete: Boolean get() = inviteCode.length == InviteCode.BODY_LENGTH
}

/**
 * Registro con equipos. Nadie elige su rol: "Crear un equipo" te hace supervisor y "Unirme con código" te da el rol del código.
 * Al terminar bien, SessionViewModel detecta la sesión y la navegación cambia sola al inicio del rol.
 */
@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val register: RegisterUseCase,
    private val previewInvite: PreviewInviteUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    // ---- navegación entre pasos ----
    fun chooseCreateTeam() = _state.update { it.copy(step = RegisterStep.CREATE_TEAM, error = null, fieldErrors = emptyMap()) }
    fun chooseJoin() = _state.update { it.copy(step = RegisterStep.JOIN_CODE, error = null, fieldErrors = emptyMap()) }

    /** Atrás dentro del registro. Devuelve true si se manejó (había un paso anterior); false = salir de la pantalla. */
    fun back(): Boolean {
        val s = _state.value
        val previous = when (s.step) {
            RegisterStep.CHOOSE -> return false
            RegisterStep.CREATE_TEAM, RegisterStep.JOIN_CODE -> RegisterStep.CHOOSE
            RegisterStep.JOIN_DETAILS -> RegisterStep.JOIN_CODE
        }
        _state.update { it.copy(step = previous, error = null, fieldErrors = emptyMap(), password = "", confirmation = "") }
        return true
    }

    // ---- campos ----
    fun onNameChange(v: String) = _state.update { it.copy(name = v, fieldErrors = it.fieldErrors - "name", error = null) }
    fun onEmailChange(v: String) = _state.update { it.copy(email = v, fieldErrors = it.fieldErrors - "email", error = null) }
    fun onPasswordChange(v: String) = _state.update { it.copy(password = v, fieldErrors = it.fieldErrors - "password", error = null) }
    fun onConfirmationChange(v: String) = _state.update { it.copy(confirmation = v, fieldErrors = it.fieldErrors - "confirmation", error = null) }
    fun onTeamNameChange(v: String) = _state.update { it.copy(teamName = v, fieldErrors = it.fieldErrors - "teamName", error = null) }

    /** Acepta lo que se escribe o se pega (con o sin "PF-"); guarda solo los 8 caracteres. */
    fun onInviteCodeChange(v: String) =
        _state.update { it.copy(inviteCode = InviteCode.sanitize(v), preview = null, fieldErrors = it.fieldErrors - "inviteCode", error = null) }

    // ---- paso "código" ----
    fun verifyCode() {
        val s = _state.value
        if (s.isVerifyingCode) return
        _state.update { it.copy(isVerifyingCode = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            previewInvite(s.inviteCode).onSuccess { preview ->
                _state.update { it.copy(isVerifyingCode = false, preview = preview, step = RegisterStep.JOIN_DETAILS) }
            }.onFailure { e -> _state.update { it.withFailure(e, isVerifyingCode = false) } }
        }
    }

    // ---- crear la cuenta ----
    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        val enrollment = when (s.step) {
            RegisterStep.CREATE_TEAM -> Enrollment.CreateTeam(s.teamName)
            RegisterStep.JOIN_DETAILS -> Enrollment.JoinTeam(s.inviteCode)
            else -> return
        }
        _state.update { it.copy(isLoading = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            register(s.name, s.email, s.password, s.confirmation, enrollment).onSuccess {
                _state.update { it.copy(isLoading = false, password = "", confirmation = "") }
            }.onFailure { e -> _state.update { it.withFailure(e, isLoading = false) } }
        }
    }

    fun errorShown() = _state.update { it.copy(error = null) }

    /**
     * Un error de campo se marca bajo su campo. Si el código dejó de servir mientras se llenaba el formulario
     * (INVITE_*), se regresa al paso del código con el aviso.
     */
    private fun RegisterUiState.withFailure(e: Throwable, isLoading: Boolean = this.isLoading, isVerifyingCode: Boolean = this.isVerifyingCode): RegisterUiState =
        when {
            e is ValidationException -> copy(isLoading = isLoading, isVerifyingCode = isVerifyingCode, fieldErrors = mapOf(e.field to e.userMessage()))
            e is ApiException && e.code.startsWith("INVITE_") ->
                copy(isLoading = isLoading, isVerifyingCode = isVerifyingCode, step = RegisterStep.JOIN_CODE, preview = null, fieldErrors = mapOf("inviteCode" to e.userMessage()))
            e is ApiException && e.code == "EMAIL_IN_USE" ->
                copy(isLoading = isLoading, isVerifyingCode = isVerifyingCode, fieldErrors = mapOf("email" to e.userMessage()))
            else -> copy(isLoading = isLoading, isVerifyingCode = isVerifyingCode, error = e.userMessage())
        }
}
