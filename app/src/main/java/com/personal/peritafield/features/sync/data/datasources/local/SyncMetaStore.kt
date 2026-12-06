package com.personal.peritafield.features.sync.data.datasources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Cuándo se bajaron por última vez los cambios del servidor, por usuario. */
class SyncMetaStore @Inject constructor(private val dataStore: DataStore<Preferences>) {
    private fun key(ownerId: String) = longPreferencesKey("last_pull_$ownerId")

    suspend fun lastPull(ownerId: String): Long? = dataStore.data.map { it[key(ownerId)] }.first()

    suspend fun setLastPull(ownerId: String, epochMs: Long) {
        dataStore.edit { it[key(ownerId)] = epochMs }
    }
}
