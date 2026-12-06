package com.personal.peritafield.features.review.di

import com.personal.peritafield.features.review.data.datasources.remote.api.ReviewApi
import com.personal.peritafield.features.review.data.repositories.ReviewRepositoryImpl
import com.personal.peritafield.features.review.domain.repositories.ReviewRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class ReviewModule {
    @Binds
    abstract fun bindReviewRepository(impl: ReviewRepositoryImpl): ReviewRepository

    companion object {
        @Provides
        @Singleton
        fun provideReviewApi(retrofit: Retrofit): ReviewApi = retrofit.create(ReviewApi::class.java)
    }
}
