package com.personal.peritafield.core.hardware.camera.di

import com.personal.peritafield.core.hardware.camera.data.CameraRepositoryImpl
import com.personal.peritafield.core.hardware.camera.domain.CameraRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CameraModule {
    @Binds
    @Singleton
    abstract fun bindCameraRepository(impl: CameraRepositoryImpl): CameraRepository
}
