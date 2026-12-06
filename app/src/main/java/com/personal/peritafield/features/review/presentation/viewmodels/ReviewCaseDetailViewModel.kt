package com.personal.peritafield.features.review.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.navigation.NavArgs
import com.personal.peritafield.core.network.ApiException
import com.personal.peritafield.core.network.NoConnectionException
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.review.domain.entities.Analyst
import com.personal.peritafield.features.review.domain.entities.IntegrityResult
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.usescases.AssignAnalystUseCase
import com.personal.peritafield.features.review.domain.usescases.ConcludeCaseUseCase
import com.personal.peritafield.features.review.domain.usescases.DeliverResultsUseCase
import com.personal.peritafield.features.review.domain.usescases.GetReviewCaseUseCase
import com.personal.peritafield.features.review.domain.usescases.ListAnalystsUseCase
import com.personal.peritafield.features.review.domain.usescases.RegisterAnalysisUseCase
import com.personal.peritafield.features.review.domain.usescases.VerifyFileIntegrityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Resultado de verificar un archivo: en curso, correcto/alterado, o error de red. */
sealed interface VerificationState {
    data object Running : VerificationState
    data class Done(val result: IntegrityResult) : VerificationState
    data class Failed(val message: String) : VerificationState
}

data class ReviewDetailUiState(
    val case: ReviewCase? = null,
    val user: User? = null,
    val analysts: List<Analyst> = emptyList(),
    /** Ya terminó de cargar la lista de analistas (para distinguir "cargando" de "vacío"). */
    val analystsLoaded: Boolean = false,
    /** Verificaciones por id de archivo (foto o audio). */
    val verifications: Map<String, VerificationState> = emptyMap(),
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
    /** Falló la carga por falta de conexión. */
    val offline: Boolean = false,
    /** El expediente ya no existe o ya no es visible para este usuario. */
    val notFound: Boolean = false,
) {
    private val role get() = user?.role
    private val status get() = case?.status

    /** Supervisor: asignar mientras el expediente esté cerrado o en análisis. */
    val canAssign: Boolean get() = role == UserRole.SUPERVISOR && (status == CaseStatus.CLOSED || status == CaseStatus.IN_ANALYSIS)
    val canConclude: Boolean get() = role == UserRole.SUPERVISOR && status == CaseStatus.IN_ANALYSIS && case?.allDelivered == true

    private val myAssignment get() = case?.assignments?.firstOrNull { it.analystId == user?.id }
    /** Analista: puede registrar resultados si está asignado, el expediente está en análisis y no entregó. */
    val canAnalyze: Boolean get() = role == UserRole.ANALYST && status == CaseStatus.IN_ANALYSIS && myAssignment?.isDelivered == false
    val canDeliver: Boolean get() = canAnalyze
}

@HiltViewModel
class ReviewCaseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getCase: GetReviewCaseUseCase,
    private val listAnalysts: ListAnalystsUseCase,
    private val assign: AssignAnalystUseCase,
    private val conclude: ConcludeCaseUseCase,
    private val registerAnalysis: RegisterAnalysisUseCase,
    private val deliver: DeliverResultsUseCase,
    private val verifyFile: VerifyFileIntegrityUseCase,
    private val session: ObserveSessionUseCase,
) : ViewModel() {

    private val caseId: String = checkNotNull(savedStateHandle[NavArgs.CASE_ID]) { "Falta el id del expediente" }
    /** Indicio abierto (solo en la ruta review/{caseId}/evidences/{evidenceId}). */
    val evidenceId: String? = savedStateHandle[NavArgs.EVIDENCE_ID]

    private val _state = MutableStateFlow(ReviewDetailUiState())
    val state: StateFlow<ReviewDetailUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.update { it.copy(isLoading = true, error = null, offline = false, notFound = false) }
        viewModelScope.launch {
            val user = session().first()
            _state.update { it.copy(user = user) }
            getCase(caseId).onSuccess { c ->
                _state.update { it.copy(case = c, isLoading = false) }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = e.userMessage(),
                        offline = e is NoConnectionException,
                        notFound = e is ApiException && e.code == "CASE_NOT_FOUND",
                    )
                }
            }
        }
    }

    /** Supervisor: carga los analistas para elegir a quién asignar. */
    fun loadAnalysts() {
        viewModelScope.launch {
            listAnalysts().onSuccess { list -> _state.update { it.copy(analysts = list, analystsLoaded = true) } }
                .onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
        }
    }

    fun assignAnalyst(analystId: String) = act { assign(caseId, analystId) }

    fun concludeCase() = act { conclude(caseId) }

    fun deliverResults() {
        val userId = _state.value.user?.id ?: return
        act { deliver(caseId, userId) }
    }

    fun addAnalysis(evidenceId: String, type: String, conclusions: String) = act {
        registerAnalysis(caseId, evidenceId, type, conclusions).fold(
            onSuccess = { getCase(caseId) },   // recarga para ver el resultado nuevo
            onFailure = { Result.failure(it) },
        )
    }

    /** Descarga el archivo y compara su SHA-256 con el que guardó el servidor (cadena de integridad). */
    fun verify(fileId: String, remoteUrl: String, expectedSha256: String?) {
        _state.update { it.copy(verifications = it.verifications + (fileId to VerificationState.Running)) }
        viewModelScope.launch {
            val next = verifyFile(remoteUrl, expectedSha256).fold(
                onSuccess = { VerificationState.Done(it) },
                onFailure = { VerificationState.Failed(it.userMessage()) },
            )
            _state.update { it.copy(verifications = it.verifications + (fileId to next)) }
        }
    }

    fun errorShown() = _state.update { it.copy(error = null, fieldErrors = emptyMap()) }

    /** Ejecuta una acción que devuelve el expediente actualizado y refleja el resultado. */
    private fun act(block: suspend () -> Result<ReviewCase>) {
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            block().onSuccess { c ->
                _state.update { it.copy(case = c, isWorking = false) }
            }.onFailure { e ->
                _state.update {
                    if (e is ValidationException) it.copy(isWorking = false, fieldErrors = mapOf(e.field to e.userMessage()), error = e.userMessage())
                    else it.copy(isWorking = false, error = e.userMessage())
                }
            }
        }
    }
}
