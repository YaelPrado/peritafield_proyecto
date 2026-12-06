package com.personal.peritafield.features.sync.domain.usescases

import com.personal.peritafield.features.sync.domain.entities.PendingSummary
import com.personal.peritafield.features.sync.domain.entities.SyncReport
import com.personal.peritafield.features.sync.domain.repositories.SyncRepository
import com.personal.peritafield.features.sync.domain.repositories.SyncScheduler
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SyncNowUseCase @Inject constructor(private val repository: SyncRepository) {
    suspend operator fun invoke(): Result<SyncReport> = repository.sync()
}

class RetryFailedUseCase @Inject constructor(
    private val repository: SyncRepository,
    private val scheduler: SyncScheduler,
) {
    suspend operator fun invoke() {
        repository.retryFailed()
        scheduler.syncSoon()
    }
}

class ObservePendingUseCase @Inject constructor(private val repository: SyncRepository) {
    operator fun invoke(): Flow<PendingSummary> = repository.observePending()
}

/** Pide una sincronización en segundo plano (tras crear un expediente o guardar un indicio, o al volver la red). */
class RequestSyncUseCase @Inject constructor(private val scheduler: SyncScheduler) {
    operator fun invoke() = scheduler.syncSoon()
}
