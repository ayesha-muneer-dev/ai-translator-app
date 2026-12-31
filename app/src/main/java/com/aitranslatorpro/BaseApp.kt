package com.aitranslatorpro

import android.app.Application
import com.aitranslatorpro.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import com.aitranslatorpro.core.config.RemoteConfigManager
import org.koin.android.ext.android.getKoin
import com.aitranslatorpro.core.notification.AppMessagingService
import org.koin.core.context.startKoin

class BaseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.aitranslatorpro.core.analytics.Analytics.init(this)
        startKoin {
            androidLogger()
            androidContext(this@BaseApp)
            modules(appModule)
        }
        // Load feature flags from Firebase Remote Config (defaults/cached values apply until it finishes).
        val isDebug = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        getKoin().get<RemoteConfigManager>().start(debug = isDebug)
        AppMessagingService.createChannel(this)
    }
}
