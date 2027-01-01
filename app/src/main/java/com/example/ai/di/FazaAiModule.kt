package com.example.ai.di

import android.content.Context
import com.example.ai.data.AndroidFazaAiKeyVault
import com.example.ai.data.FazaAiApiClient
import com.example.ai.data.FazaAiCredentialStore
import com.example.ai.data.FazaAiDao
import com.example.data.local.FazaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class FazaAiHttpClient

@Module
@InstallIn(SingletonComponent::class)
object FazaAiModule {

    @Provides
    @Singleton
    fun provideFazaAiDao(@ApplicationContext context: Context): FazaAiDao =
        FazaDatabase.getInstance(context).fazaAiDao()

    @Provides
    @Singleton
    fun provideFazaAiCredentialStore(@ApplicationContext context: Context): FazaAiCredentialStore =
        AndroidFazaAiKeyVault(context)

    @Provides
    @Singleton
    @FazaAiHttpClient
    fun provideFazaAiHttpClient(): OkHttpClient = FazaAiApiClient.defaultHttpClient()

    @Provides
    @Singleton
    fun provideFazaAiApiClient(
        @FazaAiHttpClient okHttpClient: OkHttpClient
    ): FazaAiApiClient = FazaAiApiClient(okHttpClient = okHttpClient)
}
