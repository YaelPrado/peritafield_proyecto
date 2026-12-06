package com.personal.peritafield.features.evidences.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.toGeoPoint
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.di.ApplicationScope
import com.personal.peritafield.core.hardware.HardwareState
import com.personal.peritafield.core.hardware.asHardwareState
import com.personal.peritafield.core.hardware.camera.domain.CameraRepository
import com.personal.peritafield.core.hardware.gps.domain.GpsRepository
import com.personal.peritafield.core.hardware.gps.domain.model.LocationModel
import com.personal.peritafield.core.navigation.NavArgs
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.features.evidences.domain.entities.LocationCheck
import com.personal.peritafield.features.evidences.domain.usescases.AddPhotosToEvidenceUseCase
import com.personal.peritafield.features.evidences.domain.usescases.CheckPhotoRadiusUseCase
import com.personal.peritafield.features.evidences.domain.usescases.MAX_PHOTOS_PER_EVIDENCE
import com.personal.peritafield.features.evidences.domain.usescases.ObserveEvidenceUseCase
import com.personal.peritafield.features.sync.domain.usescases.RequestSyncUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Precisión máxima (radio de error, en metros) para aceptar una foto adicional. */
const val MAX_PHOTO_ACCURACY_METERS = 25f

data class AddPhotosUiState(
    val evidence: Evidence? = null,
    val newPhotoPaths: List<String> = emptyList(),
    val location: HardwareState<LocationModel> = HardwareState.Idle,
    /** Distancia al indicio y si ya estás dentro del radio. La cámara solo se habilita dentro. */
    val radius: LocationCheck? = null,
    val isCapturing: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
) {
    val remainingSlots: Int get() = MAX_PHOTOS_PER_EVIDENCE - (evidence?.photos?.size ?: 0) - newPhotoPaths.size
    /** Precisión del GPS en metros; null si no se conoce. */
    val accuracyMeters: Float? get() = (location as? HardwareState.Active)?.data?.accuracy
    /** Si la precisión no se informa se acepta; si se informa debe ser suficiente. */
    val accuracyOk: Boolean get() = accuracyMeters?.let { it <= MAX_PHOTO_ACCURACY_METERS } ?: true
    val canTakePhoto: Boolean
        get() = radius?.withinRadius == true && accuracyOk && remainingSlots > 0 && !isCapturing && !isSaving
}

/** Agrega fotos a un indicio pendiente de sincronizar, solo dentro del radio de su ubicación. */
@HiltViewModel
class AddEvidencePhotosViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeEvidence: ObserveEvidenceUseCase,
    private val camera: CameraRepository,
    private val gps: GpsRepository,
    private val checkRadius: CheckPhotoRadiusUseCase,
    private val addPhotos: AddPhotosToEvidenceUseCase,
    private val requestSync: RequestSyncUseCase,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    private val evidenceId: String = checkNotNull(savedStateHandle[NavArgs.EVIDENCE_ID]) { "Falta el id del indicio" }
    private val _state = MutableStateFlow(AddPhotosUiState())
    val state: StateFlow<AddPhotosUiState> = _state.asStateFlow()
    private var gpsJob: Job? = null
    private var saved = false

    init {
        observeEvidence(evidenceId).onEach { e -> _state.update { it.copy(evidence = e) } }.launchIn(viewModelScope)
    }

    /** Llamar con el permiso de ubicación concedido. */
    fun startGps() {
        if (gpsJob?.isActive == true) return
        gpsJob = gps.getLocationStream().asHardwareState().onEach { loc ->
            val radius = (loc as? HardwareState.Active)?.let { checkRadius(evidenceId, it.data.toGeoPoint()) }
            _state.update { it.copy(location = loc, radius = radius) }
        }.launchIn(viewModelScope)
    }

    fun stopGps() { gpsJob?.cancel(); gpsJob = null }

    fun takePhoto() {
        if (!_state.value.canTakePhoto) return
        _state.update { it.copy(isCapturing = true, error = null) }
        viewModelScope.launch {
            camera.capturePhoto().onSuccess { p ->
                _state.update { it.copy(newPhotoPaths = it.newPhotoPaths + p.path, isCapturing = false) }
            }.onFailure { e -> _state.update { it.copy(isCapturing = false, error = e.userMessage()) } }
        }
    }

    fun removePhoto(path: String) {
        _state.update { it.copy(newPhotoPaths = it.newPhotoPaths - path) }
        viewModelScope.launch { camera.deletePhoto(path) }
    }

    fun save() {
        val s = _state.value
        if (s.isSaving) return
        _state.update { it.copy(isSaving = true, error = null) }
        val here = (s.location as? HardwareState.Active)?.data?.toGeoPoint()
        viewModelScope.launch {
            addPhotos(evidenceId, s.newPhotoPaths, here).onSuccess {
                saved = true
                requestSync()
                _state.update { it.copy(isSaving = false, saved = true) }
            }.onFailure { e ->
                _state.update { it.copy(isSaving = false, error = if (e is ValidationException) e.message else e.userMessage()) }
            }
        }
    }

    fun errorShown() = _state.update { it.copy(error = null) }

    override fun onCleared() {
        val paths = _state.value.newPhotoPaths
        if (!saved) appScope.launch { paths.forEach { camera.deletePhoto(it) } }
    }
}
