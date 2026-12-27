package com.example.browser.di

import com.example.browser.data.BrowserAdBlockRuleDao
import com.example.browser.data.BrowserBookmarkDao
import com.example.browser.data.BrowserDownloadDao
import com.example.browser.data.BrowserHistoryDao
import com.example.data.local.FazaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BrowserHttpClient

@Module
@InstallIn(SingletonComponent::class)
object BrowserModule {

    @Provides
    @Singleton
    fun provideBrowserBookmarkDao(database: FazaDatabase): BrowserBookmarkDao =
        database.browserBookmarkDao()

    @Provides
    @Singleton
    fun provideBrowserHistoryDao(database: FazaDatabase): BrowserHistoryDao =
        database.browserHistoryDao()

    @Provides
    @Singleton
    fun provideBrowserDownloadDao(database: FazaDatabase): BrowserDownloadDao =
        database.browserDownloadDao()

    @Provides
    @Singleton
    fun provideBrowserAdBlockRuleDao(database: FazaDatabase): BrowserAdBlockRuleDao =
        database.browserAdBlockRuleDao()

    @Provides
    @Singleton
    @BrowserHttpClient
    fun provideBrowserHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectionPool(okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES))
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
}
