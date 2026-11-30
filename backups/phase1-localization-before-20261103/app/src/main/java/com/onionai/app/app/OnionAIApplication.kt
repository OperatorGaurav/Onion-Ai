package com.onionai.app

import android.app.Application
import com.onionai.app.di.AppModule

/**
 * Application class for OnionAI.
 * Holds the manual DI container (AppModule) for Phase 1.
 * No DI framework - per Architecture decision, manual constructor injection
 * is sufficient for current scope.
 */
class OnionAIApplication : Application() {
    val appModule by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { AppModule(this) }

    override fun onCreate() {
        super.onCreate()
        // AppModule initializes ViewModels and interface stubs lazily
    }
}
