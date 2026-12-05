package com.personal.peritafield.core.hardware.microphone.di

import com.personal.peritafield.core.hardware.microphone.data.AudioRecorderRepositoryImpl
import com.personal.peritafield.core.hardware.microphone.data.SpeechRepositoryImpl
import com.personal.peritafield.core.hardware.microphone.domain.AudioRecorderRepository
import com.personal.peritafield.core.hardware.microphone.domain.SpeechRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MicrophoneModule {

    @Binds
    @Singleton
    abstract fun bindAudioRecorderRepository(impl: AudioRecorderRepositoryImpl): AudioRecorderRepository

    @Binds
    @Singleton
    abstract fun bindSpeechRepository(impl: SpeechRepositoryImpl): SpeechRepository
}
