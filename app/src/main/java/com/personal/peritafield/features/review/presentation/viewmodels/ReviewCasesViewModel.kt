package com.personal.peritafield.features.review.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.network.NoConnectionException
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.entities.ReviewFilter
import com.personal.peritafield.features.review.domain.usescases.ListReviewCasesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewCasesUiState(
    /** Todos los expedientes recibidos; [visible] ya aplica filtro y búsqueda. */
    val all: List<ReviewCase> = emptyList(),
    val filter: ReviewFilter = ReviewFilter.ALL,
    val query: String = "",
    val isLoading: Boolean = true,
    val error: String? = null,
    /** El error fue por falta de conexión (se muestra "Este rol necesita internet"). */
    val offline: Boolean = false,
) {
    val visible: List<ReviewCase>
        get() {
            val q = query.trim()
            return all.filter { c ->
                c.status in filter.statuses &&
                    (q.isEmpty() || c.title.contains(q, ignoreCase = true) || c.folio.contains(q, ignoreCase = true))
            }
        }
}

/** Lista de expedientes de supervisor (todos) o analista (asignados). Necesita red: no hay copia local. */
@HiltViewModel
class ReviewCasesViewModel @Inject constructor(
    private val listCases: ListReviewCasesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ReviewCasesUiState())
    val state: StateFlow<ReviewCasesUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null, offline = false) }
        viewModelScope.launch {
            listCases().onSuccess { list ->
                _state.update { it.copy(all = list, isLoading = false) }
            }.onFailure { e ->
                _state.update { it.copy(isLoading = false, error = e.userMessage(), offline = e is NoConnectionException) }
            }
        }
    }

    fun selectFilter(filter: ReviewFilter) = _state.update { it.copy(filter = filter) }
    fun onQueryChange(q: String) = _state.update { it.copy(query = q) }
    fun errorShown() = _state.update { it.copy(error = null) }
}
