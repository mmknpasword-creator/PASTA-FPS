package com.pastafps.core.model

import android.graphics.Bitmap
import com.pastafps.core.common.AppResult
import com.pastafps.core.model.launch.AppAvailability

/** Starts a game's launcher activity. Implemented with PackageManager in :core:data. */
interface GameLauncher {
    fun launch(packageName: String): AppResult<Unit>
}

/** Returns a cached, downscaled launcher icon, or null when the package is not visible. */
interface AppIconProvider {
    suspend fun icon(packageName: String): Bitmap?
}

/** Reports whether a package can be started right now. Implemented in :core:data. */
interface AppAvailabilityChecker {
    suspend fun check(packageName: String): AppAvailability
}
