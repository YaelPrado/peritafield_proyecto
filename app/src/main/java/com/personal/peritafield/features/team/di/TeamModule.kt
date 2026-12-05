package com.personal.peritafield.features.team.di

import com.personal.peritafield.features.team.data.datasources.remote.api.TeamApi
import com.personal.peritafield.features.team.data.repositories.TeamRepositoryImpl
import com.personal.peritafield.features.team.domain.repositories.TeamRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class TeamModule {
    @Binds
    abstract fun bindTeamRepository(impl: TeamRepositoryImpl): TeamRepository

    companion object {
        @Provides
        @Singleton
        fun provideTeamApi(retrofit: Retrofit): TeamApi = retrofit.create(TeamApi::class.java)
    }
}
