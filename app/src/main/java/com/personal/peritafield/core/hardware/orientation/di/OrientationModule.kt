package com.personal.peritafield.core.hardware.orientation.di

import android.content.Context
import android.hardware.SensorManager
import com.personal.peritafield.core.hardware.orientation.data.OrientationRepositoryImpl
import com.personal.peritafield.core.hardware.orientation.domain.OrientationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class OrientationModule {

    @Binds
    @Singleton
    abstract fun bindOrientationRepository(impl: OrientationRepositoryImpl): OrientationRepository

    companion object {
        @Provides
        @Singleton
        fun provideSensorManager(@ApplicationContext context: Context): SensorManager? =
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
}
