package com.personal.peritafield.features.sync.di

import com.personal.peritafield.features.sync.data.WorkManagerSyncScheduler
import com.personal.peritafield.features.sync.data.repositories.SyncRepositoryImpl
import com.personal.peritafield.features.sync.domain.repositories.SyncRepository
import com.personal.peritafield.features.sync.domain.repositories.SyncScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {
    @Binds abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository
    @Binds abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler
}
