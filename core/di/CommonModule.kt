package com.personal.peritafield.core.di

import com.personal.peritafield.core.common.IdGenerator
import com.personal.peritafield.core.common.UuidIdGenerator
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CommonModule {

    @Binds
    @Singleton
    abstract fun bindIdGenerator(impl: UuidIdGenerator): IdGenerator

    companion object {
        // Zona del dispositivo: el folio lleva la fecha local del perito (clock.millis() es el mismo instante en cualquier zona).
        // java.time.Clock (cuidado con el import: no kotlin.time.Clock). minSdk 26 ya incluye java.time.
        // En pruebas se usa Clock.fixed(Instant.parse("2026-11-27T10:00:00Z"), ZoneOffset.UTC).
        @Provides
        @Singleton
        fun provideClock(): Clock = Clock.systemDefaultZone()
    }
}
