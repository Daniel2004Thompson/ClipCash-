package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.ads.AdManager
import com.example.data.CoinRepository
import com.example.data.DataStoreCoinRepository
import com.example.data.NetworkMonitor
import com.example.data.SupabaseSessionStore
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class ClipCashApp : Application(), ImageLoaderFactory {
    val adManager: AdManager by lazy { AdManager() }
    val coinRepository: CoinRepository by lazy { DataStoreCoinRepository(this) }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(this) }
    val sessionStore: SupabaseSessionStore by lazy { SupabaseSessionStore(this) }

    private val sharedImageHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .callFactory { request -> sharedImageHttpClient.newCall(request) }
            .respectCacheHeaders(false)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
    }
}
