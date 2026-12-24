package com.pastafps.app

import android.app.Application
import com.pastafps.app.settings.AppLanguage

class PastaFpsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Arabic is the default language. Runs once; a stored user choice always wins.
        AppLanguage.ensureDefault()
    }
}
