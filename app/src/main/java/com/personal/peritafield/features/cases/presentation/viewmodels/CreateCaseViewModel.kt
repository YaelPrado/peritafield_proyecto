package com.personal.peritafield.features.cases.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.toGeoPoint
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.hardware.gps.domain.GpsRepository
import com.personal.peritafield.features.cases.domain.entities.NewCase
import com.personal.peritafield.features.cases.domain.usescases.CreateCaseUseCase
import com.personal.peritafield.features.sync.domain.usescases.RequestSyncUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateCaseUiState(
    /** Folio opcional; si se deja vacío se genera uno. */
    val folio: String = "",
    val title: String = "",
    val description: String = "",
    /** Ubicación del lugar; se captura con el GPS al pedirlo (opcional). */
    val location: GeoPoint? = null,
    val isLocating: Boolean = false,
    val isSaving: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
    /** Id del expediente creado: la pantalla navega a su detalle y llama [consumeCreated]. */
    val createdCaseId: String? = null,
)

@HiltViewModel
class CreateCaseViewModel @Inject constructor(
    private val createCase: CreateCaseUseCase,
    private val gps: GpsRepository,
    private val requestSync: RequestSyncUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CreateCaseUiState())
    val state: StateFlow<CreateCaseUiState> = _state.asStateFlow()

    fun onFolioChange(v: String) = _state.update { it.copy(folio = v, fieldErrors = it.fieldErrors - "folio") }
    fun onTitleChange(v: String) = _state.update { it.copy(title = v, fieldErrors = it.fieldErrors - "title") }
    fun onDescriptionChange(v: String) = _state.update { it.copy(description = v, fieldErrors = it.fieldErrors - "description") }

    /** Llamar solo con el permiso de ubicación concedido. */
    fun captureLocation() {
        if (_state.value.isLocating) return
        _state.update { it.copy(isLocating = true, error = null) }
        viewModelScope.launch {
            gps.getCurrentLocation().onSuccess { loc ->
                _state.update { it.copy(location = loc.toGeoPoint(), isLocating = false) }
            }.onFailure { e ->
                _state.update { it.copy(isLocating = false, error = e.userMessage()) }
            }
        }
    }

    fun clearLocation() = _state.update { it.copy(location = null) }

    fun save() {
        val s = _state.value
        if (s.isSaving) return
        _state.update { it.copy(isSaving = true, error = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            createCase(NewCase(s.folio.ifBlank { null }, s.title, s.description.ifBlank { null }, s.location))
                .onSuccess { case ->
                    requestSync()
                    _state.update { it.copy(isSaving = false, createdCaseId = case.id) }
                }.onFailure { e ->
                    _state.update {
                        if (e is ValidationException) it.copy(isSaving = false, fieldErrors = mapOf(e.field to e.userMessage()))
                        else it.copy(isSaving = false, error = e.userMessage())
                    }
                }
        }
    }

    fun consumeCreated() = _state.update { it.copy(createdCaseId = null) }
}
