package com.personal.peritafield.features.sync.data

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.personal.peritafield.core.common.NotAuthenticatedException
import com.personal.peritafield.core.network.ApiException
import com.personal.peritafield.features.sync.domain.repositories.SyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: SyncRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val result = repository.sync()
        val report = result.getOrNull()
        return when {
            report != null && report.stoppedOffline -> Result.retry()
            report != null -> Result.success()
            result.exceptionOrNull() is NotAuthenticatedException -> Result.success()   // no hay sesión: nada que hacer
            result.exceptionOrNull() is ApiException -> Result.failure()
            else -> Result.retry()
        }
    }
}
