package com.personal.peritafield.features.sync.domain.repositories

import com.personal.peritafield.features.sync.domain.entities.PendingSummary
import com.personal.peritafield.features.sync.domain.entities.SyncReport
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    /** Sube lo pendiente (expedientes primero, luego indicios) y baja lo nuevo del servidor. */
    suspend fun sync(): Result<SyncReport>

    /** Vuelve a poner en PENDING lo que falló, para reintentarlo. */
    suspend fun retryFailed()

    fun observePending(): Flow<PendingSummary>
}

/** Programa la sincronización en segundo plano (implementado con WorkManager). */
interface SyncScheduler {
    /** Una sincronización en cuanto haya red. */
    fun syncSoon()

    /** Sincronización periódica mientras haya sesión. */
    fun schedulePeriodic()

    fun cancelAll()
}
