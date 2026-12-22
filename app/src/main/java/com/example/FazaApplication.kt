package com.example

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import com.example.util.AppLocaleManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FazaApplication : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(base))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocaleManager.syncDefaultLocale(this)
    }
}
