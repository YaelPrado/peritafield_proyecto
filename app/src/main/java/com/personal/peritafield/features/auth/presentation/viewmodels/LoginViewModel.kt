package com.personal.peritafield.features.auth.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.features.auth.domain.usescases.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    /** Campo con error (email, password) y su mensaje. */
    val fieldErrors: Map<String, String> = emptyMap(),
    /** Error general (credenciales, sin conexión, demasiados intentos...). */
    val error: String? = null,
)

/** Login. Al terminar bien, SessionViewModel detecta la sesión y la navegación cambia sola al inicio del rol. */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val login: LoginUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(v: String) = _state.update { it.copy(email = v, fieldErrors = it.fieldErrors - "email", error = null) }
    fun onPasswordChange(v: String) = _state.update { it.copy(password = v, fieldErrors = it.fieldErrors - "password", error = null) }

    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        _state.update { it.copy(isLoading = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            login(s.email, s.password).onSuccess {
                _state.update { it.copy(isLoading = false, password = "") }
            }.onFailure { e ->
                _state.update {
                    if (e is ValidationException) it.copy(isLoading = false, fieldErrors = mapOf(e.field to e.userMessage()))
                    else it.copy(isLoading = false, error = e.userMessage())
                }
            }
        }
    }
}
