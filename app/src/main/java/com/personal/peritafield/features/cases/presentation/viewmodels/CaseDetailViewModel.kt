package com.personal.peritafield.features.cases.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.network.ConnectivityObserver
import com.personal.peritafield.core.navigation.NavArgs
import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.usescases.CloseCaseUseCase
import com.personal.peritafield.features.cases.domain.usescases.ObserveCaseUseCase
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.usescases.ObserveEvidencesUseCase
import com.personal.peritafield.features.sync.domain.usescases.RetryFailedUseCase
import com.personal.peritafield.features.sync.domain.usescases.SyncNowUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CaseDetailUiState(
    val case: Case? = null,
    val evidences: List<Evidence> = emptyList(),
    val isLoading: Boolean = true,
    val isClosing: Boolean = false,
    /** Diálogo de confirmación al tocar la etiqueta "Abierto". */
    val showCloseDialog: Boolean = false,
    val error: String? = null,
    /** Hay red en el teléfono. */
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    /** Mensaje de una sola vez (la pantalla lo muestra y llama messageShown). */
    val message: String? = null,
) {
    val notFound: Boolean get() = !isLoading && case == null
    /** Se puede capturar solo si está abierto. */
    val canCapture: Boolean get() = case?.isOpen == true
    val canClose: Boolean get() = case?.isOpen == true && !isClosing
    /** Algo del expediente o de sus indicios aún no está en el servidor (hay que sincronizar antes de cerrar). */
    val hasUnsynced: Boolean get() = case != null && (case.syncState != SyncState.SYNCED || evidences.any { it.syncState != SyncState.SYNCED })
    val hasFailed: Boolean get() = case?.syncState == SyncState.FAILED || evidences.any { it.syncState == SyncState.FAILED }
}

private data class DetailTransient(
    val closing: Boolean = false,
    val syncing: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

@HiltViewModel
class CaseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeCase: ObserveCaseUseCase,
    observeEvidences: ObserveEvidencesUseCase,
    private val closeCase: CloseCaseUseCase,
    private val retryFailed: RetryFailedUseCase,
    private val syncNow: SyncNowUseCase,
    connectivity: ConnectivityObserver,
) : ViewModel() {

    private val caseId: String = checkNotNull(savedStateHandle[NavArgs.CASE_ID]) { "Falta el id del expediente" }
    private val transient = MutableStateFlow(DetailTransient())
    private val showDialog = MutableStateFlow(false)

    val state: StateFlow<CaseDetailUiState> = combine(
        combine(observeCase(caseId), observeEvidences(caseId)) { c, e -> c to e },
        transient, showDialog, connectivity.isOnline(),
    ) { (case, evidences), t, dialog, online ->
        CaseDetailUiState(
            case, evidences, isLoading = false, isClosing = t.closing, showCloseDialog = dialog, error = t.error,
            isOnline = online, isSyncing = t.syncing, message = t.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CaseDetailUiState())

    /** El usuario tocó la etiqueta "Abierto": pide confirmar. */
    fun requestClose() { if (state.value.canClose) showDialog.value = true }

    fun dismissClose() { if (!transient.value.closing) showDialog.value = false }

    /** El usuario confirmó el diálogo (todo ya sincronizado). */
    fun confirmClose() {
        if (transient.value.closing) return
        transient.update { it.copy(closing = true, error = null) }
        viewModelScope.launch { finishClose(closeCase(caseId).map { it as Any? }) }
    }

    /** Hay pendientes: sincroniza y, si todo llegó al servidor, cierra. */
    fun syncAndClose() {
        if (transient.value.closing) return
        transient.update { it.copy(closing = true, error = null) }
        viewModelScope.launch {
            val sync = syncNow()
            val report = sync.getOrNull()
            when {
                sync.isFailure -> finishClose(Result.failure<Any?>(sync.exceptionOrNull()!!))
                report?.stoppedOffline == true ->
                    finishClose(Result.failure<Any?>(IllegalStateException("Sin conexión: conéctate para cerrar el expediente.")))
                else -> finishClose(closeCase(caseId).map { it as Any? })
            }
        }
    }

    private fun finishClose(result: Result<Any?>) {
        showDialog.value = false
        val error = result.exceptionOrNull()?.userMessage()
        transient.update {
            it.copy(
                closing = false, error = error,
                message = if (error == null) "Expediente cerrado. Se avisó al supervisor." else it.message,
            )
        }
    }

    /** Botón "Sincronizar". */
    fun sync() {
        if (transient.value.syncing) return
        transient.update { it.copy(syncing = true, error = null) }
        viewModelScope.launch {
            val result = syncNow()
            val failure = result.exceptionOrNull()?.userMessage()
            val message = when {
                failure != null -> null
                result.getOrNull()?.stoppedOffline == true -> "Sin conexión: se sincronizará al volver la red."
                else -> null
            }
            transient.update { it.copy(syncing = false, error = failure, message = message) }
        }
    }

    fun retryFailedItems() {
        viewModelScope.launch { retryFailed() }
    }

    fun errorShown() = transient.update { it.copy(error = null) }

    fun messageShown() = transient.update { it.copy(message = null) }
}
