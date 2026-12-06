package com.personal.peritafield.features.evidences.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.core.common.toGeoPoint
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.di.ApplicationScope
import com.personal.peritafield.core.hardware.HardwareState
import com.personal.peritafield.core.hardware.asHardwareState
import com.personal.peritafield.core.hardware.camera.domain.CameraRepository
import com.personal.peritafield.core.hardware.gps.domain.GpsRepository
import com.personal.peritafield.core.hardware.gps.domain.model.LocationModel
import com.personal.peritafield.core.hardware.microphone.domain.AudioRecorderRepository
import com.personal.peritafield.core.hardware.microphone.domain.SpeechRepository
import com.personal.peritafield.core.hardware.microphone.domain.model.SpeechEvent
import com.personal.peritafield.core.hardware.orientation.domain.OrientationRepository
import com.personal.peritafield.core.hardware.orientation.domain.model.HeadingModel
import com.personal.peritafield.core.navigation.NavArgs
import com.personal.peritafield.features.evidences.domain.entities.NewEvidence
import com.personal.peritafield.features.evidences.domain.usescases.MAX_PHOTOS_PER_EVIDENCE
import com.personal.peritafield.features.evidences.domain.usescases.SaveEvidenceUseCase
import com.personal.peritafield.features.sync.domain.usescases.RequestSyncUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CapturedAudio(val path: String, val durationMs: Long)

data class CaptureUiState(
    val photoPaths: List<String> = emptyList(),
    val audio: CapturedAudio? = null,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0,
    val description: String = "",
    val isDictating: Boolean = false,
    val dictationPartial: String = "",
    val location: HardwareState<LocationModel> = HardwareState.Idle,
    val heading: HardwareState<HeadingModel> = HardwareState.Idle,
    val isCapturingPhoto: Boolean = false,
    val isSaving: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
    val savedEvidenceId: String? = null,
) {
    val canAddPhoto: Boolean get() = photoPaths.size < MAX_PHOTOS_PER_EVIDENCE && !isCapturingPhoto && !isSaving
    /** Basta con una foto, un audio o una observación (misma regla que el dominio); no mientras se graba. */
    val canSave: Boolean
        get() = (photoPaths.isNotEmpty() || audio != null || description.isNotBlank()) && !isRecording && !isSaving
    /** Hay algo capturado que se perdería al salir. */
    val hasChanges: Boolean
        get() = photoPaths.isNotEmpty() || audio != null || isRecording || description.isNotBlank()
}

/**
 * Captura de un indicio: fotos, audio, dictado, GPS y brújula en vivo.
 * Los archivos viven en almacenamiento privado desde que se crean; si el usuario sale sin guardar, se borran.
 * Los permisos los pide la pantalla (PermissionGate) antes de llamar a los métodos de hardware.
 */
@HiltViewModel
class CaptureEvidenceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val camera: CameraRepository,
    private val gps: GpsRepository,
    private val orientation: OrientationRepository,
    private val recorder: AudioRecorderRepository,
    private val speech: SpeechRepository,
    private val saveEvidence: SaveEvidenceUseCase,
    private val requestSync: RequestSyncUseCase,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    private val caseId: String = checkNotNull(savedStateHandle[NavArgs.CASE_ID]) { "Falta el id del expediente" }

    private val _state = MutableStateFlow(CaptureUiState())
    val state: StateFlow<CaptureUiState> = _state.asStateFlow()

    private var sensorsJob: Job? = null
    private var recordingJob: Job? = null
    private var dictationJob: Job? = null
    private var saved = false

    // ---- sensores (GPS + brújula) ----

    /** Empieza a leer GPS y brújula. Llamar al entrar a la pantalla con permisos concedidos. */
    fun startSensors() {
        if (sensorsJob?.isActive == true) return
        val jobs = viewModelScope.launch {
            launch {
                gps.getLocationStream().asHardwareState().onEach { loc ->
                    _state.update { it.copy(location = loc) }
                }.launchIn(this)
            }
            launch {
                orientation.getHeadingStream().asHardwareState()
                    .onEach { h -> _state.update { it.copy(heading = h) } }.launchIn(this)
            }
        }
        sensorsJob = jobs
    }

    fun stopSensors() {
        sensorsJob?.cancel()
        sensorsJob = null
    }

    // ---- fotos ----

    fun takePhoto() {
        val s = _state.value
        if (!s.canAddPhoto) return
        _state.update { it.copy(isCapturingPhoto = true, error = null) }
        viewModelScope.launch {
            camera.capturePhoto().onSuccess { photo ->
                _state.update { it.copy(photoPaths = it.photoPaths + photo.path, isCapturingPhoto = false) }
            }.onFailure { e ->
                _state.update { it.copy(isCapturingPhoto = false, error = e.userMessage()) }
            }
        }
    }

    fun removePhoto(path: String) {
        _state.update { it.copy(photoPaths = it.photoPaths - path) }
        viewModelScope.launch { camera.deletePhoto(path) }
    }

    // ---- audio ----

    fun startRecording() {
        if (_state.value.isRecording) return
        _state.value.audio?.let { discardAudio() }
        recorder.start().onSuccess {
            _state.update { it.copy(isRecording = true, recordingElapsedMs = 0, error = null) }
            recordingJob = recorder.elapsedMs().onEach { ms -> _state.update { it.copy(recordingElapsedMs = ms) } }
                .launchIn(viewModelScope)
        }.onFailure { e -> _state.update { it.copy(error = e.userMessage()) } }
    }

    fun stopRecording() {
        if (!_state.value.isRecording) return
        recordingJob?.cancel()
        viewModelScope.launch {
            recorder.stop().onSuccess { rec ->
                _state.update { it.copy(isRecording = false, audio = CapturedAudio(rec.path, rec.durationMs)) }
            }.onFailure { e ->
                _state.update { it.copy(isRecording = false, error = e.userMessage()) }
            }
        }
    }

    fun discardAudio() {
        val path = _state.value.audio?.path ?: return
        _state.update { it.copy(audio = null) }
        viewModelScope.launch { recorder.delete(path) }
    }

    // ---- descripción y dictado ----

    fun onDescriptionChange(text: String) = _state.update { it.copy(description = text, fieldErrors = it.fieldErrors - "description") }

    fun startDictation() {
        if (_state.value.isDictating || !speech.isAvailable()) return
        dictationJob = speech.listen().onEach { event ->
            when (event) {
                SpeechEvent.Listening -> _state.update { it.copy(isDictating = true, dictationPartial = "") }
                is SpeechEvent.Partial -> _state.update { it.copy(dictationPartial = event.text) }
                is SpeechEvent.Final -> _state.update {
                    it.copy(isDictating = false, dictationPartial = "", description = appendText(it.description, event.text))
                }
                is SpeechEvent.Failure -> _state.update {
                    it.copy(isDictating = false, dictationPartial = "", error = event.reason.message)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun stopDictation() {
        dictationJob?.cancel()
        _state.update { it.copy(isDictating = false, dictationPartial = "") }
    }

    private fun appendText(current: String, addition: String) =
        if (current.isBlank()) addition else current.trimEnd() + " " + addition

    // ---- guardar ----

    fun save() {
        val s = _state.value
        if (s.isSaving || s.isRecording) return
        _state.update { it.copy(isSaving = true, error = null, fieldErrors = emptyMap()) }
        val location: GeoPoint? = (s.location as? HardwareState.Active)?.data?.toGeoPoint()
        val heading: Float? = (s.heading as? HardwareState.Active)?.data?.degrees
        viewModelScope.launch {
            saveEvidence(
                NewEvidence(
                    caseId = caseId, photoPaths = s.photoPaths, audioPath = s.audio?.path,
                    audioDurationMs = s.audio?.durationMs ?: 0, description = s.description,
                    location = location, headingDegrees = heading,
                ),
            ).onSuccess { evidence ->
                saved = true
                requestSync()
                _state.update { it.copy(isSaving = false, savedEvidenceId = evidence.id) }
            }.onFailure { e ->
                _state.update {
                    if (e is ValidationException) it.copy(isSaving = false, fieldErrors = mapOf(e.field to e.userMessage()), error = e.userMessage())
                    else it.copy(isSaving = false, error = e.userMessage())
                }
            }
        }
    }

    fun errorShown() = _state.update { it.copy(error = null) }

    override fun onCleared() {
        // Sin guardar: no dejar fotos ni audio huérfanos en el teléfono.
        val s = _state.value
        val wasRecording = s.isRecording
        if (!saved) {
            appScope.launch {
                if (wasRecording) recorder.cancel()
                s.photoPaths.forEach { camera.deletePhoto(it) }
                s.audio?.let { recorder.delete(it.path) }
            }
        }
    }
}
