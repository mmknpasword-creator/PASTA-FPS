package com.pastafps.core.data.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.pastafps.core.common.AppResult
import com.pastafps.core.common.UnavailableReason
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.GameLauncher

/**
 * Launches a game through its launcher activity.
 *
 * getLaunchIntentForPackage returns null both when the package is not installed and when
 * Android hides it from PASTA FPS. Both cases are reported as NOT_VISIBLE, with the
 * limitation documented in PERMISSIONS.md and KNOWN_LIMITATIONS.md.
 */
class PackageGameLauncher(private val context: Context) : GameLauncher {

    override fun launch(packageName: String): AppResult<Unit> {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return AppResult.Failure(UnavailableReason.NotAvailable(FailureCodes.NOT_VISIBLE))
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            AppResult.Success(Unit)
        } catch (e: ActivityNotFoundException) {
            AppResult.Failure(UnavailableReason.NotAvailable(FailureCodes.LAUNCH_FAILED))
        } catch (e: SecurityException) {
            AppResult.Failure(UnavailableReason.NotAvailable(FailureCodes.LAUNCH_FAILED))
        }
    }
}
