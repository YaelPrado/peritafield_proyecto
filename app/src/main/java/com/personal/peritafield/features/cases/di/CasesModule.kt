package com.personal.peritafield.features.cases.di

import com.personal.peritafield.features.cases.data.datasources.remote.api.CasesApi
import com.personal.peritafield.features.cases.data.repositories.CaseRepositoryImpl
import com.personal.peritafield.features.cases.domain.repositories.CaseRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class CasesModule {
    @Binds
    abstract fun bindCaseRepository(impl: CaseRepositoryImpl): CaseRepository

    companion object {
        @Provides
        @Singleton
        fun provideCasesApi(retrofit: Retrofit): CasesApi = retrofit.create(CasesApi::class.java)
    }
}
