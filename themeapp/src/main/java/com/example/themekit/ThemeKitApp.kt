package com.example.themekit

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ThemeKitApp : Application(), SingletonImageLoader.Factory {
    // Coil 3 không bật network fetcher mặc định; thêm OkHttp để tải thumbnail từ CDN Kika.
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory()) }
            .build()
}
