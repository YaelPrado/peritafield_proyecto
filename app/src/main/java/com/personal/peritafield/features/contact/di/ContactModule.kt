package com.personal.peritafield.features.contact.di

import com.personal.peritafield.features.contact.data.datasources.remote.api.ContactApi
import com.personal.peritafield.features.contact.data.repositories.ContactRepositoryImpl
import com.personal.peritafield.features.contact.domain.repositories.ContactRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class ContactModule {
    @Binds
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

    companion object {
        @Provides
        @Singleton
        fun provideContactApi(retrofit: Retrofit): ContactApi = retrofit.create(ContactApi::class.java)
    }
}
