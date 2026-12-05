package com.personal.peritafield.features.notifications.data.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.personal.peritafield.core.di.ApplicationScope
import com.personal.peritafield.features.notifications.domain.repositories.DeviceTokenRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Recibe los push del servidor. Mensaje esperado (FCM HTTP v1): `notification.title/body` y `data.caseId`.
 * Con la app en segundo plano, Android muestra `notification` por su cuenta; aquí se cubre el primer plano.
 */
@AndroidEntryPoint
class PeritaMessagingService : FirebaseMessagingService() {

    @Inject lateinit var repository: DeviceTokenRepository
    @Inject lateinit var notifications: NotificationHelper
    @Inject @field:ApplicationScope lateinit var appScope: CoroutineScope

    override fun onNewToken(token: String) {
        appScope.launch { repository.onNewToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "PeritaField"
        val body = message.notification?.body ?: message.data["body"] ?: return
        notifications.show(title, body, message.data["caseId"])
    }
}
