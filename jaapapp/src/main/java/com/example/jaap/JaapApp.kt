package com.example.jaap

import android.app.Application
import com.example.jaap.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class JaapApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@JaapApp)
            modules(appModule)
        }
    }
}
