package com.personal.peritafield.features.notifications.data.datasources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.firebase.messaging.FirebaseMessaging
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine

/** Pide el token a Firebase y recuerda cuál fue el último que se registró en el servidor. */
class FcmTokenSource @Inject constructor(private val dataStore: DataStore<Preferences>) {

    private val lastRegistered = stringPreferencesKey("fcm_registered_token")

    /** Lanza excepción si Firebase no está configurado (falta google-services.json): el llamador la absorbe. */
    suspend fun currentToken(): String = suspendCancellableCoroutine { cont ->
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resumeWithException(it) }
    }

    suspend fun lastRegisteredToken(): String? = dataStore.data.map { it[lastRegistered] }.first()

    suspend fun saveRegistered(token: String?) {
        dataStore.edit { if (token == null) it.remove(lastRegistered) else it[lastRegistered] = token }
    }
}
