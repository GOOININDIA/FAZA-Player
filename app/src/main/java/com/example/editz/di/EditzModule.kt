package com.example.editz.di

import android.content.Context
import com.example.data.local.FazaDatabase
import com.example.editz.billing.BillingRepository
import com.example.editz.billing.StubBillingRepository
import com.example.editz.data.EditzProjectDao
import com.example.editz.engine.EditzImageProcessor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class EditzBindingsModule {
    @Binds
    @Singleton
    abstract fun bindBillingRepository(impl: StubBillingRepository): BillingRepository
}

@Module
@InstallIn(SingletonComponent::class)
object EditzProvidesModule {

    @Provides
    @Singleton
    fun provideFazaDatabase(@ApplicationContext context: Context): FazaDatabase =
        FazaDatabase.getInstance(context)

    @Provides
    @Singleton
    fun provideEditzProjectDao(database: FazaDatabase): EditzProjectDao =
        database.editzProjectDao()

    @Provides
    @Singleton
    fun provideEditzImageProcessor(@ApplicationContext context: Context): EditzImageProcessor =
        EditzImageProcessor(context)
}
