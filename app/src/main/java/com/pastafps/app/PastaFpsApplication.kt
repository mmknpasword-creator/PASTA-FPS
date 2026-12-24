package com.pastafps.app

import android.app.Application
import com.pastafps.app.di.AppContainer
import com.pastafps.app.settings.AppLanguage

class PastaFpsApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Arabic is the default language. A stored user choice always wins.
        AppLanguage.ensureDefault()
    }
}
