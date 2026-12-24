package com.pastafps.core.data.platform

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.pastafps.core.common.AppResult
import com.pastafps.core.common.UnavailableReason
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.InstalledApp
import com.pastafps.core.model.InstalledAppsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Discovers launchable apps using ONLY the launcher intent filter.
 *
 * Android 11+ package visibility: apps are visible here because the manifest declares a
 * <queries> entry for ACTION_MAIN + CATEGORY_LAUNCHER. No QUERY_ALL_PACKAGES permission is used.
 * Apps without a launcher activity (for example some background or TV-only components) are not listed.
 */
class PackageInstalledAppsRepository(
    private val packageManager: PackageManager,
    private val selfPackage: String,
    private val io: CoroutineDispatcher,
) : InstalledAppsRepository {

    override suspend fun loadLaunchableApps(): AppResult<List<InstalledApp>> = withContext(io) {
        try {
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            val resolved = packageManager.queryIntentActivities(launcherIntent, PackageManager.MATCH_DEFAULT_ONLY)

            val apps = resolved.asSequence()
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != selfPackage }
                .mapNotNull { packageName ->
                    try {
                        val info = packageManager.getApplicationInfo(packageName, 0)
                        InstalledApp(
                            packageName = packageName,
                            label = packageManager.getApplicationLabel(info).toString(),
                            suggestedGame = isGame(info),
                        )
                    } catch (e: PackageManager.NameNotFoundException) {
                        null // removed between query and lookup
                    }
                }
                .sortedBy { it.label.lowercase() }
                .toList()

            AppResult.Success(apps)
        } catch (e: SecurityException) {
            AppResult.Failure(UnavailableReason.NotAvailable(FailureCodes.DATABASE))
        }
    }

    /** Best-effort: the app declares itself as a game (category, or the legacy isGame flag). */
    private fun isGame(info: ApplicationInfo): Boolean =
        info.category == ApplicationInfo.CATEGORY_GAME ||
            (info.flags and ApplicationInfo.FLAG_IS_GAME) != 0
}
