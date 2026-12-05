package com.personal.peritafield.core.hardware.microphone.domain

import com.personal.peritafield.core.hardware.microphone.domain.model.SpeechEvent
import kotlinx.coroutines.flow.Flow

/** Dictado: convierte la voz en texto para la observación del indicio (SpeechRecognizer). */
interface SpeechRepository {
    fun isAvailable(): Boolean

    /**
     * Escucha una frase. Cancelar la recolección detiene el dictado.
     * Falla con SecurityException (sin permiso) o HardwareUnavailableException (sin servicio de voz).
     */
    fun listen(languageTag: String = "es-MX"): Flow<SpeechEvent>
}
