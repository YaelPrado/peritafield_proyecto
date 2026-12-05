package com.personal.peritafield.features.notifications.data.repositories

import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.network.ApiCaller
import com.personal.peritafield.core.storage.SessionStorage
import com.personal.peritafield.features.notifications.data.datasources.local.FcmTokenSource
import com.personal.peritafield.features.notifications.data.datasources.remote.api.DevicesApi
import com.personal.peritafield.features.notifications.data.datasources.remote.models.RegisterDeviceRequest
import com.personal.peritafield.features.notifications.domain.repositories.DeviceTokenRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceTokenRepositoryImpl @Inject constructor(
    private val api: DevicesApi,
    private val apiCaller: ApiCaller,
    private val tokens: FcmTokenSource,
    private val session: SessionStorage,
) : DeviceTokenRepository {

    override suspend fun registerCurrentToken(): Result<Unit> = runCatchingCancellable { tokens.currentToken() }
        .mapCatching { token -> send(token).getOrThrow() }

    override suspend fun unregisterCurrentToken(): Result<Unit> {
        val token = tokens.lastRegisteredToken() ?: return Result.success(Unit)
        val result = apiCaller.call { api.unregister(token) }
        tokens.saveRegistered(null)   // aunque falle la red, se olvida: al volver a entrar se registra de nuevo
        return result
    }

    override suspend fun onNewToken(token: String) {
        if (session.currentUserId() != null) send(token)
    }

    private suspend fun send(token: String): Result<Unit> {
        if (session.currentUserId() == null) return Result.success(Unit)
        if (tokens.lastRegisteredToken() == token) return Result.success(Unit)
        return apiCaller.call { api.register(RegisterDeviceRequest(token)) }
            .onSuccess { tokens.saveRegistered(token) }
    }
}
