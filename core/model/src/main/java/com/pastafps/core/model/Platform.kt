package com.pastafps.core.model

import android.graphics.Bitmap
import com.pastafps.core.common.AppResult

/** Starts a game's launcher activity. Implemented with PackageManager in :core:data. */
interface GameLauncher {
    fun launch(packageName: String): AppResult<Unit>
}

/** Returns a cached, downscaled launcher icon, or null when the package is not visible. */
interface AppIconProvider {
    suspend fun icon(packageName: String): Bitmap?
}
