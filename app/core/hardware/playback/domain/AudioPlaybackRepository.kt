package com.personal.peritafield.core.hardware.playback.domain

import kotlinx.coroutines.flow.Flow

/** Eventos de una reproducción. Terminan con [Completed] o con una excepción en el flujo. */
sealed interface PlaybackEvent {
    data object Preparing : PlaybackEvent
    data class Playing(val positionMs: Long, val durationMs: Long) : PlaybackEvent
    data object Completed : PlaybackEvent
}

/** Reproduce una nota de voz local (ruta) o remota (ruta de la API, requiere token). */
interface AudioPlaybackRepository {
    /** Cancelar la recolección detiene y libera el reproductor. Falla con HardwareUnavailableException o IOException. */
    fun play(path: String?, remoteUrl: String?): Flow<PlaybackEvent>
}
