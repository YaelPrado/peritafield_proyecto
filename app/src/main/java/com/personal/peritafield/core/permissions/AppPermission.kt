package com.personal.peritafield.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Permisos de la app agrupados por hardware.
 * [requested] es lo que se pide al usuario; [required] es lo mínimo para considerarlo concedido.
 */
enum class AppPermission(val requested: List<String>, val required: List<String>) {
    Camera(
        requested = listOf(Manifest.permission.CAMERA),
        required = listOf(Manifest.permission.CAMERA),
    ),
    Microphone(
        requested = listOf(Manifest.permission.RECORD_AUDIO),
        required = listOf(Manifest.permission.RECORD_AUDIO),
    ),
    // Se exige la ubicación precisa: una aproximada no sirve para ubicar un indicio.
    Location(
        requested = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
        required = listOf(Manifest.permission.ACCESS_FINE_LOCATION),
    ),

    // Solo Android 13+ pide permiso para notificar; antes siempre está concedido. No es obligatorio para usar la app.
    Notifications(
        requested = if (Build.VERSION.SDK_INT >= 33) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList(),
        required = if (Build.VERSION.SDK_INT >= 33) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList(),
    );

    fun isGranted(context: Context): Boolean =
        required.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
}
