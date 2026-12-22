package com.example.qr.di

import com.example.data.local.FazaDatabase
import com.example.qr.data.QrHistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object QrModule {

    @Provides
    @Singleton
    fun provideQrHistoryDao(database: FazaDatabase): QrHistoryDao =
        database.qrHistoryDao()
}
