package com.personal.peritafield.features.contact.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import com.personal.peritafield.features.contact.domain.usescases.SendContactMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContactUiState(
    /** null = aún se está leyendo la sesión; true = con sesión (no se piden nombre ni correo); false = sin sesión. */
    val signedIn: Boolean? = null,
    val name: String = "",
    val email: String = "",
    val subject: String = "",
    val message: String = "",
    val isSending: Boolean = false,
    val sent: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    /** Error al enviar (sin conexión, servidor). Conserva lo escrito para reintentar. */
    val error: String? = null,
)

/** Formulario de Contáctame: se envía a la API (POST /contact). Los datos del equipo y los intents los muestra la pantalla. */
@HiltViewModel
class ContactViewModel @Inject constructor(
    private val sendMessage: SendContactMessageUseCase,
    observeSession: ObserveSessionUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ContactUiState())
    val state: StateFlow<ContactUiState> = _state.asStateFlow()

    init {
        // Con sesión el formulario no pide nombre ni correo; si cambia la sesión, el formulario se ajusta solo.
        viewModelScope.launch {
            observeSession().collect { user -> _state.update { it.copy(signedIn = user != null) } }
        }
    }

    fun onNameChange(v: String) = _state.update { it.copy(name = v, fieldErrors = it.fieldErrors - "name", error = null, sent = false) }
    fun onEmailChange(v: String) = _state.update { it.copy(email = v, fieldErrors = it.fieldErrors - "email", error = null, sent = false) }

    fun onSubjectChange(v: String) = _state.update { it.copy(subject = v, fieldErrors = it.fieldErrors - "subject", error = null, sent = false) }
    fun onMessageChange(v: String) = _state.update { it.copy(message = v, fieldErrors = it.fieldErrors - "message", error = null, sent = false) }

    fun send() {
        val s = _state.value
        if (s.isSending) return
        _state.update { it.copy(isSending = true, error = null, fieldErrors = emptyMap(), sent = false) }
        viewModelScope.launch {
            sendMessage(s.subject, s.message, signedIn = s.signedIn == true, name = s.name, email = s.email).onSuccess {
                _state.update { ContactUiState(signedIn = it.signedIn, sent = true) }
            }.onFailure { e ->
                _state.update {
                    if (e is ValidationException) it.copy(isSending = false, fieldErrors = mapOf(e.field to e.userMessage()))
                    else it.copy(isSending = false, error = e.userMessage())
                }
            }
        }
    }
}
