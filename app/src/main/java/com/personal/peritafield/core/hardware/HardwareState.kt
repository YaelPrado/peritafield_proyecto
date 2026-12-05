package com.personal.peritafield.core.hardware

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Estado de un componente de hardware, tal como lo ve la interfaz.
 * Permite degradar con elegancia si falta un sensor o se niega un permiso.
 */
sealed interface HardwareState<out T> {
    /** Todavía no se ha intentado usar. */
    data object Idle : HardwareState<Nothing>
    data class Unavailable(val reason: String = "") : HardwareState<Nothing>
    data object PermissionRequired : HardwareState<Nothing>
    data class Active<T>(val data: T) : HardwareState<T>
    data class Error(val message: String) : HardwareState<Nothing>
}

/** Traduce una excepción del hardware al estado que debe mostrar la pantalla. */
fun Throwable.toHardwareError(): HardwareState<Nothing> = when (this) {
    is SecurityException -> HardwareState.PermissionRequired
    is HardwareUnavailableException -> HardwareState.Unavailable(message.orEmpty())
    else -> HardwareState.Error(message ?: "Error en el hardware")
}

/** Convierte un flujo de datos del hardware en un flujo de estados (valor → Active, fallo → estado de error). */
fun <T> Flow<T>.asHardwareState(): Flow<HardwareState<T>> =
    map<T, HardwareState<T>> { HardwareState.Active(it) }
        .catch { emit(it.toHardwareError()) }
