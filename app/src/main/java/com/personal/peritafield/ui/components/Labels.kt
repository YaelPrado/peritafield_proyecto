package com.personal.peritafield.ui.components

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun CaseStatus.label(): String = when (this) {
    CaseStatus.OPEN -> "Abierto"
    CaseStatus.CLOSED -> "Cerrado"
    CaseStatus.IN_ANALYSIS -> "En análisis"
    CaseStatus.CONCLUDED -> "Concluido"
}

fun UserRole.label(): String = when (this) {
    UserRole.EXPERT -> "Perito de campo"
    UserRole.SUPERVISOR -> "Supervisor"
    UserRole.ANALYST -> "Analista forense"
}

fun SyncState.label(): String = when (this) {
    SyncState.PENDING -> "Pendiente"
    SyncState.SYNCED -> "Sincronizado"
    SyncState.FAILED -> "Error al sincronizar"
}

private val locale = Locale.forLanguageTag("es-MX")
private val dateTimeFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", locale)
private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", locale)

/** Fecha y hora local del dispositivo, por ejemplo "27/11/2026 09:15". */
fun formatDateTime(epochMs: Long): String = dateTimeFormat.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

fun formatDate(epochMs: Long): String = dateFormat.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

/** "19.43260, -99.13320 (±8 m)"; la precisión solo si se conoce. */
fun GeoPoint.format(): String {
    val coords = String.format(locale, "%.5f, %.5f", latitude, longitude)
    return accuracy?.let { "$coords (±${it.toInt()} m)" } ?: coords
}

/** Milisegundos → "m:ss". */
fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

/** Huella SHA-256 abreviada para mostrar ("a1b2c3d4…9f0e"). */
fun String.abbreviateHash(): String = if (length <= 16) this else take(8) + "…" + takeLast(6)
