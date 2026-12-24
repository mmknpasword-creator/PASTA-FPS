package com.pastafps.app.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Per-app language control. Uses AppCompat's per-app locale storage, so the choice
 * persists without a custom preferences store and without touching the system locale.
 */
object AppLanguage {
    const val TAG_ARABIC = "ar"
    const val TAG_ENGLISH = "en"

    fun ensureDefault() {
        if (AppCompatDelegate.getApplicationLocales().isEmpty) {
            set(TAG_ARABIC)
        }
    }

    fun set(languageTag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
    }

    fun current(): String? =
        AppCompatDelegate.getApplicationLocales().toLanguageTags().takeIf { it.isNotBlank() }
}
