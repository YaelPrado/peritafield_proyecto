package com.personal.peritafield.features.notifications.di

import com.personal.peritafield.features.notifications.data.datasources.remote.api.DevicesApi
import com.personal.peritafield.features.notifications.data.repositories.DeviceTokenRepositoryImpl
import com.personal.peritafield.features.notifications.domain.repositories.DeviceTokenRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {
    @Binds
    abstract fun bindDeviceTokenRepository(impl: DeviceTokenRepositoryImpl): DeviceTokenRepository

    companion object {
        @Provides
        @Singleton
        fun provideDevicesApi(retrofit: Retrofit): DevicesApi = retrofit.create(DevicesApi::class.java)
    }
}
