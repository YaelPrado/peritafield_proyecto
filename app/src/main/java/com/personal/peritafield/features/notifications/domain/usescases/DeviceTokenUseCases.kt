package com.personal.peritafield.features.notifications.domain.usescases

import com.personal.peritafield.features.notifications.domain.repositories.DeviceTokenRepository
import javax.inject.Inject

/** Se llama al iniciar sesión (o abrir la app con sesión). Un fallo no debe estorbar al usuario. */
class RegisterDeviceUseCase @Inject constructor(private val repository: DeviceTokenRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.registerCurrentToken()
}

class UnregisterDeviceUseCase @Inject constructor(private val repository: DeviceTokenRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.unregisterCurrentToken()
}
