package com.personal.peritafield.core.storage

import com.personal.peritafield.core.network.TokenProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

data class StoredSession(
    val userId: String,
    val name: String,
    val email: String,
    val role: String,
    val accessToken: String,
    val refreshToken: String,
    val teamName: String = "",
)

/**
 * Sesión en DataStore. Guarda una copia en memoria porque el interceptor de red necesita
 * el token de forma síncrona. Nota: DataStore vive en el almacenamiento privado de la app
 * (allowBackup=false), pero no está cifrado.
 */
@Singleton
class SessionStorage @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : TokenProvider {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val NAME = stringPreferencesKey("name")
        val EMAIL = stringPreferencesKey("email")
        val ROLE = stringPreferencesKey("role")
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val TEAM_NAME = stringPreferencesKey("team_name")
    }

    @Volatile private var cache: StoredSession? = null
    @Volatile private var loaded = false

    /** La sesión actual, como flujo (null = sin sesión). */
    val session: Flow<StoredSession?> = dataStore.data.map { it.toSession() }

    fun currentUserId(): String? = current()?.userId

    override fun accessToken(): String? = current()?.accessToken
    override fun refreshToken(): String? = current()?.refreshToken

    suspend fun save(session: StoredSession) {
        dataStore.edit {
            it[Keys.USER_ID] = session.userId
            it[Keys.NAME] = session.name
            it[Keys.EMAIL] = session.email
            it[Keys.ROLE] = session.role
            it[Keys.ACCESS] = session.accessToken
            it[Keys.REFRESH] = session.refreshToken
            it[Keys.TEAM_NAME] = session.teamName
        }
        cache = session
        loaded = true
    }

    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        val existing = current() ?: return   // la sesión se cerró mientras se renovaba
        save(existing.copy(accessToken = accessToken, refreshToken = refreshToken))
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
        cache = null
        loaded = true
    }

    private fun current(): StoredSession? {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    cache = runBlocking { dataStore.data.first().toSession() }
                    loaded = true
                }
            }
        }
        return cache
    }

    private fun Preferences.toSession(): StoredSession? {
        val id = this[Keys.USER_ID] ?: return null
        return StoredSession(
            userId = id,
            name = this[Keys.NAME].orEmpty(),
            email = this[Keys.EMAIL].orEmpty(),
            role = this[Keys.ROLE] ?: "EXPERT",
            accessToken = this[Keys.ACCESS] ?: return null,
            refreshToken = this[Keys.REFRESH] ?: return null,
            teamName = this[Keys.TEAM_NAME].orEmpty(),
        )
    }
}
