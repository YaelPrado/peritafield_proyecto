package com.personal.peritafield.core.hardware.microphone.domain.model

/** Lo que ocurre durante un dictado. El flujo termina después de [Final] o [Failure]. */
sealed interface SpeechEvent {
    data object Listening : SpeechEvent
    data class Partial(val text: String) : SpeechEvent
    data class Final(val text: String) : SpeechEvent
    data class Failure(val reason: SpeechError) : SpeechEvent
}

enum class SpeechError(val message: String) {
    NoPermission("Falta el permiso del micrófono"),
    NoMatch("No se entendió lo que dijiste. Intenta de nuevo"),
    Timeout("No se detectó voz"),
    Network("El dictado necesita conexión en este dispositivo"),
    Busy("El reconocimiento de voz está ocupado. Intenta de nuevo"),
    Unknown("No se pudo completar el dictado"),
}
