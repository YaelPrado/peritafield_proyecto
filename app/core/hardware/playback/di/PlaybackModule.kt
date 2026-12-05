package com.personal.peritafield.core.hardware.playback.di

import com.personal.peritafield.core.hardware.playback.data.AudioPlaybackRepositoryImpl
import com.personal.peritafield.core.hardware.playback.domain.AudioPlaybackRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackModule {
    @Binds
    abstract fun bindAudioPlaybackRepository(impl: AudioPlaybackRepositoryImpl): AudioPlaybackRepository
}
