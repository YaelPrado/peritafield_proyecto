package com.personal.peritafield.features.sync.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.network.ConnectivityObserver
import com.personal.peritafield.features.sync.domain.entities.PendingSummary
import com.personal.peritafield.features.sync.domain.entities.SyncReport
import com.personal.peritafield.features.sync.domain.usescases.ObservePendingUseCase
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

data class SyncUiState(
    val pending: PendingSummary = PendingSummary(0, 0),
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    /** Resultado de la última sincronización hecha desde esta pantalla (éxito, error parcial o cortada por falta de red). */
    val lastReport: SyncReport? = null,
    /** Error total (servidor no disponible, sesión). */
    val error: String? = null,
) {
    val isUpToDate: Boolean get() = pending.isEmpty && !isSyncing
    val hasPartialError: Boolean get() = (lastReport?.failed ?: 0) > 0 || pending.failed > 0
}

/** P-08 · Sincronización: pendientes, fallidos, sincronizar todo y reintentar fallidos. */
@HiltViewModel
class SyncViewModel @Inject constructor(
    observePending: ObservePendingUseCase,
    private val syncNow: SyncNowUseCase,
    private val retryFailed: RetryFailedUseCase,
    connectivity: ConnectivityObserver,
) : ViewModel() {

    private val local = MutableStateFlow(Triple(false, null as SyncReport?, null as String?))   // (sincronizando, reporte, error)

    val state: StateFlow<SyncUiState> = combine(observePending(), connectivity.isOnline(), local) { pending, online, (syncing, report, error) ->
        SyncUiState(pending, online, syncing, report, error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncUiState())

    fun syncAll() {
        if (local.value.first) return
        local.value = Triple(true, null, null)
        viewModelScope.launch {
            syncNow().onSuccess { report -> local.value = Triple(false, report, null) }
                .onFailure { e -> local.value = Triple(false, null, e.userMessage()) }
        }
    }

    /** Marca los fallidos como pendientes y los vuelve a intentar. */
    fun retryFailedItems() {
        if (local.value.first) return
        viewModelScope.launch {
            retryFailed()
            syncAll()
        }
    }

    fun errorShown() = local.update { Triple(it.first, it.second, null) }
}
