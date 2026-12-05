package com.personal.peritafield.core.hardware.microphone.domain

import com.personal.peritafield.core.hardware.microphone.domain.model.AudioRecordingModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Notas de voz (MediaRecorder, AAC en .m4a). El micrófono es uno solo: no grabar y dictar a la vez. */
interface AudioRecorderRepository {
    val isRecording: StateFlow<Boolean>

    fun isMicrophoneAvailable(): Boolean

    /** Falla con SecurityException (sin permiso) o HardwareUnavailableException (sin micrófono). */
    fun start(): Result<Unit>

    /** Milisegundos transcurridos; emite cada 250 ms mientras se graba y 0 si no. */
    fun elapsedMs(): Flow<Long>

    /** Termina y guarda la grabación. Falla si fue demasiado corta. */
    suspend fun stop(): Result<AudioRecordingModel>

    /** Descarta la grabación en curso, si hay una. */
    suspend fun cancel()

    /** Borra una nota de voz ya guardada. */
    suspend fun delete(path: String)
}
