package com.personal.peritafield.features.evidences.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.navigation.NavArgs
import com.personal.peritafield.features.cases.domain.usescases.ObserveCaseUseCase
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.usescases.MAX_PHOTOS_PER_EVIDENCE
import com.personal.peritafield.features.evidences.domain.usescases.ObserveEvidenceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class EvidenceDetailUiState(
    val evidence: Evidence? = null,
    val isLoading: Boolean = true,
    /** El expediente del indicio sigue abierto. */
    val caseOpen: Boolean = false,
) {
    /**
     * "Agregar fotos" solo procede con el expediente abierto, el indicio aún sin subir (inmutabilidad),
     * con ubicación (el radio se mide desde ella) y con cupo de fotos.
     */
    val canAddPhotos: Boolean
        get() = evidence != null && caseOpen && evidence.syncState == SyncState.PENDING &&
            evidence.location != null && evidence.photos.size < MAX_PHOTOS_PER_EVIDENCE
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EvidenceDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeEvidence: ObserveEvidenceUseCase,
    observeCase: ObserveCaseUseCase,
) : ViewModel() {
    private val evidenceId: String = checkNotNull(savedStateHandle[NavArgs.EVIDENCE_ID]) { "Falta el id del indicio" }

    val state: StateFlow<EvidenceDetailUiState> = observeEvidence(evidenceId)
        .flatMapLatest { evidence ->
            if (evidence == null) flowOf(EvidenceDetailUiState(null, isLoading = false))
            else observeCase(evidence.caseId).map { case ->
                EvidenceDetailUiState(evidence, isLoading = false, caseOpen = case?.isOpen == true)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EvidenceDetailUiState())
}
