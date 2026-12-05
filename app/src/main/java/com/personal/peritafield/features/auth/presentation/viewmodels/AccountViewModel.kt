package com.personal.peritafield.features.auth.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.auth.domain.usescases.LogoutUseCase
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import com.personal.peritafield.features.sync.domain.entities.PendingSummary
import com.personal.peritafield.features.sync.domain.usescases.ObservePendingUseCase
import com.personal.peritafield.features.sync.domain.usescases.SyncNowUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val user: User? = null,
    /** Solo cuenta para el perito (los demás roles no tienen datos locales). */
    val pending: PendingSummary = PendingSummary(0, 0),
    val showLogoutDialog: Boolean = false,
    /** Cerrar sesión con elementos sin sincronizar (perito). */
    val showPendingDialog: Boolean = false,
    val isSyncing: Boolean = false,
    val isLoggingOut: Boolean = false,
    val message: String? = null,
) {
    val pendingCount: Int get() = pending.pending + pending.failed
}

private data class Transient(
    val showLogout: Boolean = false,
    val showPending: Boolean = false,
    val syncing: Boolean = false,
    val loggingOut: Boolean = false,
    val message: String? = null,
)

/** Cuenta / menú: datos del usuario y cierre de sesión (con aviso si el perito tiene pendientes). */
@HiltViewModel
class AccountViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    observePending: ObservePendingUseCase,
    private val syncNow: SyncNowUseCase,
    private val logout: LogoutUseCase,
) : ViewModel() {

    private val transient = MutableStateFlow(Transient())

    val state: StateFlow<AccountUiState> = combine(
        observeSession(),
        observePending(),
        transient,
    ) { user, pending, t ->
        AccountUiState(
            user = user,
            pending = if (user?.role == UserRole.EXPERT) pending else PendingSummary(0, 0),
            showLogoutDialog = t.showLogout,
            showPendingDialog = t.showPending,
            isSyncing = t.syncing,
            isLoggingOut = t.loggingOut,
            message = t.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountUiState())

    fun requestLogout() {
        val s = state.value
        val hasPending = s.user?.role == UserRole.EXPERT && s.pendingCount > 0
        transient.update { it.copy(showLogout = !hasPending, showPending = hasPending) }
    }

    fun dismiss() = transient.update { it.copy(showLogout = false, showPending = false) }

    fun confirmLogout() {
        if (transient.value.loggingOut) return
        transient.update { it.copy(loggingOut = true) }
        // Al cerrar, SessionViewModel detecta que no hay sesión y la navegación vuelve al Login.
        viewModelScope.launch {
            logout()
            transient.update { it.copy(loggingOut = false, showLogout = false, showPending = false) }
        }
    }

    fun syncFirst() {
        if (transient.value.syncing) return
        transient.update { it.copy(syncing = true) }
        viewModelScope.launch {
            val message = syncNow().fold(
                onSuccess = { r -> if (r.stoppedOffline) "Sin conexión: no se pudo sincronizar." else "Sincronización terminada." },
                onFailure = { it.userMessage() },
            )
            transient.update { it.copy(syncing = false, showPending = false, message = message) }
        }
    }

    fun messageShown() = transient.update { it.copy(message = null) }
}
