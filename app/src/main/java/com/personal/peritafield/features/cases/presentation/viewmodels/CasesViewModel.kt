package com.personal.peritafield.features.cases.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.entities.CaseFilter
import com.personal.peritafield.features.cases.domain.entities.CaseCounts
import com.personal.peritafield.features.cases.domain.entities.CaseTab
import com.personal.peritafield.features.cases.domain.entities.counts
import com.personal.peritafield.features.cases.domain.usescases.ObserveCasesUseCase
import com.personal.peritafield.features.sync.domain.entities.PendingSummary
import com.personal.peritafield.features.sync.domain.usescases.ObservePendingUseCase
import com.personal.peritafield.features.sync.domain.usescases.RetryFailedUseCase
import com.personal.peritafield.features.sync.domain.usescases.SyncNowUseCase
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.network.ConnectivityObserver
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CasesUiState(
    val cases: List<Case> = emptyList(),
    val query: String = "",
    val tab: CaseTab = CaseTab.ALL,
    /** Totales del panel de inicio (no dependen del filtro). */
    val counts: CaseCounts = CaseCounts(0, 0, 0),
    val pending: PendingSummary = PendingSummary(0, 0),
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    /** Mensaje de una sola vez (la pantalla lo muestra y llama [messageShown]). */
    val message: String? = null,
    /** Hay red en el teléfono (no garantiza que el servidor responda). */
    val isOnline: Boolean = true,
    /** La última sincronización falló (sirve para el estado de error con lista vacía). */
    val error: String? = null,
)

private data class CasesAux(
    val pending: PendingSummary,
    val transient: Pair<Boolean, String?>,
    val isOnline: Boolean,
    val error: String?,
)

/** Dashboard "Mis expedientes": lista (desde Room), búsqueda, filtro por estado, estado de sincronización. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CasesViewModel @Inject constructor(
    observeCases: ObserveCasesUseCase,
    observePending: ObservePendingUseCase,
    private val syncNow: SyncNowUseCase,
    private val retryFailed: RetryFailedUseCase,
    connectivity: ConnectivityObserver,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val tab = MutableStateFlow(CaseTab.ALL)
    private val filter = combine(query, tab) { q, t -> CaseFilter(q, t.statuses) }
    private val transient = MutableStateFlow(Pair(false, null as String?))   // (sincronizando, mensaje)
    private val loadError = MutableStateFlow<String?>(null)

    val state: StateFlow<CasesUiState> = combine(
        filter.flatMapLatest { f -> observeCases(f) },
        observeCases(CaseFilter()),
        query,
        tab,
        combine(observePending(), transient, connectivity.isOnline(), loadError) { p, t, online, e ->
            CasesAux(p, t, online, e)
        },
    ) { cases, all, q, t, aux ->
        val (syncing, message) = aux.transient
        CasesUiState(
            cases, q, t, all.counts(), aux.pending, isLoading = false, isSyncing = syncing, message = message,
            isOnline = aux.isOnline, error = aux.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CasesUiState())

    fun onQueryChange(q: String) { query.value = q }

    fun selectTab(newTab: CaseTab) { tab.value = newTab }

    fun refresh() {
        if (transient.value.first) return
        transient.value = true to null
        loadError.value = null
        viewModelScope.launch {
            val result = syncNow()
            loadError.value = result.exceptionOrNull()?.userMessage()
            val message = result.fold(
                onSuccess = { r -> if (r.stoppedOffline) "Sin conexión: se sincronizará al volver la red." else null },
                onFailure = { it.userMessage() },
            )
            transient.value = false to message
        }
    }

    fun retryFailedItems() {
        viewModelScope.launch { retryFailed() }
    }

    fun messageShown() = transient.update { it.first to null }
}
