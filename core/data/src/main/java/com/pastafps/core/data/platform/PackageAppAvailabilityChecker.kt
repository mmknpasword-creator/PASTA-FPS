package com.pastafps.core.data.platform

import android.content.pm.PackageManager
import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.launch.resolveAvailability
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Gathers PackageManager facts and delegates the decision to [resolveAvailability].
 *
 * Limitation: a package hidden by package visibility looks the same as an uninstalled one,
 * so both report NOT_INSTALLED.
 */
class PackageAppAvailabilityChecker(
    private val packageManager: PackageManager,
    private val io: CoroutineDispatcher,
) : AppAvailabilityChecker {

    override suspend fun check(packageName: String): AppAvailability = withContext(io) {
        val info = try {
            packageManager.getApplicationInfo(packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            return@withContext AppAvailability.NOT_INSTALLED
        } catch (e: SecurityException) {
            return@withContext AppAvailability.NOT_INSTALLED
        }

        val disabledBySetting = try {
            when (packageManager.getApplicationEnabledSetting(packageName)) {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> true
                else -> false
            }
        } catch (e: IllegalArgumentException) {
            false
        }

        resolveAvailability(
            installed = true,
            appEnabled = info.enabled,
            disabledBySetting = disabledBySetting,
            hasLauncherIntent = packageManager.getLaunchIntentForPackage(packageName) != null,
        )
    }
}
