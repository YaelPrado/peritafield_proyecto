package com.personal.peritafield.core.fakes

import com.personal.peritafield.core.hardware.camera.domain.CameraRepository
import com.personal.peritafield.core.hardware.camera.domain.model.PhotoModel
import com.personal.peritafield.core.hardware.gps.domain.GpsRepository
import com.personal.peritafield.core.hardware.gps.domain.model.LocationModel
import com.personal.peritafield.core.hardware.microphone.domain.AudioRecorderRepository
import com.personal.peritafield.core.hardware.microphone.domain.SpeechRepository
import com.personal.peritafield.core.hardware.microphone.domain.model.AudioRecordingModel
import com.personal.peritafield.core.hardware.microphone.domain.model.SpeechEvent
import com.personal.peritafield.core.hardware.orientation.domain.OrientationRepository
import com.personal.peritafield.core.hardware.orientation.domain.model.HeadingModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

/*
 * Implementaciones falsas del hardware para probar los ViewModel en la JVM (runTest + Turbine),
 * sin teléfono, cámara ni sensores. El dominio no depende de android.*, por eso se pueden usar aquí.
 */

class FakeGpsRepository(
    var available: Boolean = true,
    var enabled: Boolean = true,
) : GpsRepository {
    val locations = MutableSharedFlow<LocationModel>(extraBufferCapacity = 16)
    var currentLocation: Result<LocationModel> =
        Result.success(LocationModel(latitude = 16.7569, longitude = -93.1292, accuracy = 5f))

    override fun hasGpsFeature() = available
    override fun isLocationEnabled() = enabled
    override fun getLocationStream(intervalMs: Long, maxAccuracyMeters: Float): Flow<LocationModel> = locations
    override suspend fun getCurrentLocation(maxAccuracyMeters: Float) = currentLocation
}

class FakeOrientationRepository(var available: Boolean = true) : OrientationRepository {
    val headings = MutableSharedFlow<HeadingModel>(extraBufferCapacity = 16)

    override fun isAvailable() = available
    override fun getHeadingStream(sampleMs: Long): Flow<HeadingModel> = headings
}

class FakeCameraRepository(var available: Boolean = true) : CameraRepository {
    val deleted = mutableListOf<String>()
    var nextPhoto: Result<PhotoModel> =
        Result.success(PhotoModel(path = "/fake/foto.jpg", capturedAt = 1_000L, sizeBytes = 2_048L))

    override fun isCameraAvailable() = available
    override suspend fun capturePhoto() = nextPhoto
    override suspend fun deletePhoto(path: String) {
        deleted += path
    }
}

class FakeAudioRecorderRepository(var available: Boolean = true) : AudioRecorderRepository {
    private val recording = MutableStateFlow(false)
    override val isRecording: StateFlow<Boolean> = recording.asStateFlow()

    var result: Result<AudioRecordingModel> =
        Result.success(AudioRecordingModel(path = "/fake/nota.m4a", durationMs = 8_400L, sizeBytes = 4_096L))

    override fun isMicrophoneAvailable() = available
    override fun start(): Result<Unit> {
        recording.value = true
        return Result.success(Unit)
    }

    override fun elapsedMs(): Flow<Long> = flowOf(0L)
    override suspend fun stop(): Result<AudioRecordingModel> {
        recording.value = false
        return result
    }

    override suspend fun cancel() {
        recording.value = false
    }

    override suspend fun delete(path: String) = Unit
}

class FakeSpeechRepository(var available: Boolean = true) : SpeechRepository {
    val events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 16)

    override fun isAvailable() = available
    override fun listen(languageTag: String): Flow<SpeechEvent> = events
}
