package com.personal.peritafield.features.evidences.di

import com.personal.peritafield.features.evidences.data.datasources.remote.api.EvidencesApi
import com.personal.peritafield.features.evidences.data.repositories.EvidenceRepositoryImpl
import com.personal.peritafield.features.evidences.domain.repositories.EvidenceRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class EvidencesModule {
    @Binds
    abstract fun bindEvidenceRepository(impl: EvidenceRepositoryImpl): EvidenceRepository

    companion object {
        @Provides
        @Singleton
        fun provideEvidencesApi(retrofit: Retrofit): EvidencesApi = retrofit.create(EvidencesApi::class.java)
    }
}
