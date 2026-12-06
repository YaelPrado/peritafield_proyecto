package com.personal.peritafield.features.sync.domain.entities

/** Resumen de una sincronización. */
data class SyncReport(
    val casesUploaded: Int = 0,
    val evidencesUploaded: Int = 0,
    val failed: Int = 0,
    val casesDownloaded: Int = 0,
    val evidencesDownloaded: Int = 0,
    /** Se cortó por falta de red: lo pendiente se reintentará. */
    val stoppedOffline: Boolean = false,
)

/** Lo que falta por subir, para el indicador de la pantalla. */
data class PendingSummary(val pending: Int, val failed: Int) {
    val isEmpty: Boolean get() = pending == 0 && failed == 0
}
