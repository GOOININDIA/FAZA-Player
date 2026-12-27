package com.example.music.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

sealed class OnlineFetchResult<out T> {
    data class Success<T>(val data: T, val isFromCache: Boolean = false) : OnlineFetchResult<T>()
    data class Failure(val message: String, val isOffline: Boolean = false) : OnlineFetchResult<Nothing>()
}

object OnlineNetworkHelper {
    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
