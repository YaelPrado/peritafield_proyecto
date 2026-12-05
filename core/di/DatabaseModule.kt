package com.personal.peritafield.core.di

import android.content.Context
import androidx.room.Room
import com.personal.peritafield.core.database.AppDatabase
import com.personal.peritafield.core.database.CaseDao
import com.personal.peritafield.core.database.EvidenceDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        // Sin fallbackToDestructiveMigration a propósito: borraría evidencias sin sincronizar.
        Room.databaseBuilder(context, AppDatabase::class.java, "peritafield.db").build()

    @Provides fun provideCaseDao(db: AppDatabase): CaseDao = db.caseDao()
    @Provides fun provideEvidenceDao(db: AppDatabase): EvidenceDao = db.evidenceDao()
}
