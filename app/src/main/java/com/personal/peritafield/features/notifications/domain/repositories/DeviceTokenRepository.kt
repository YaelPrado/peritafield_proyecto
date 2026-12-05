package com.personal.peritafield.features.notifications.domain.repositories

interface DeviceTokenRepository {
    /** Obtiene el token FCM del dispositivo y lo registra en el servidor (si cambió o no se había enviado). */
    suspend fun registerCurrentToken(): Result<Unit>

    /** Da de baja el token en el servidor. Llamar ANTES de borrar la sesión (necesita el Bearer). */
    suspend fun unregisterCurrentToken(): Result<Unit>

    /** Android entregó un token nuevo (rotación). Se registra si hay sesión. */
    suspend fun onNewToken(token: String)
}
