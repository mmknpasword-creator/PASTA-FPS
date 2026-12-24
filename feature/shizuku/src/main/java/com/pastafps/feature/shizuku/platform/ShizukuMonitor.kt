package com.pastafps.feature.shizuku.platform

import android.content.Context
import android.content.pm.PackageManager
import com.pastafps.feature.shizuku.domain.BinderState
import com.pastafps.feature.shizuku.domain.PermissionState
import com.pastafps.feature.shizuku.domain.ShizukuSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

/**
 * Observes the Shizuku service through the official API and publishes [ShizukuSnapshot].
 *
 * Listeners are registered only between [start] and [stop]. The owning screen calls both, so no
 * listener or background work exists while the Shizuku screen is closed. Nothing starts at app launch.
 *
 * [requestPermission] shows Shizuku's own authorization prompt. It is called only from an explicit
 * user action on the Shizuku screen.
 *
 * UNVERIFIED: all Shizuku.* calls follow the official API for 13.x and have not run on a device.
 */
class ShizukuMonitor(private val context: Context) {

    private val packageManager = context.packageManager
    private val state = MutableStateFlow(ShizukuSnapshot())
    val snapshot: StateFlow<ShizukuSnapshot> = state.asStateFlow()

    private var started = false

    private val onBinderReceived = Shizuku.OnBinderReceivedListener { refresh() }
    private val onBinderDead = Shizuku.OnBinderDeadListener { refresh() }
    private val onPermissionResult = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
        if (requestCode == REQUEST_CODE) refresh()
    }

    @Synchronized
    fun start() {
        if (started) return
        started = true
        runCatching { Shizuku.addBinderReceivedListenerSticky(onBinderReceived) }
        runCatching { Shizuku.addBinderDeadListener(onBinderDead) }
        runCatching { Shizuku.addRequestPermissionResultListener(onPermissionResult) }
        refresh()
    }

    @Synchronized
    fun stop() {
        if (!started) return
        started = false
        runCatching { Shizuku.removeBinderReceivedListener(onBinderReceived) }
        runCatching { Shizuku.removeBinderDeadListener(onBinderDead) }
        runCatching { Shizuku.removeRequestPermissionResultListener(onPermissionResult) }
    }

    fun refresh() {
        state.value = read(previous = state.value)
    }

    /** Asks Shizuku to show its authorization prompt. Returns false when the request cannot be made. */
    fun requestPermission(): Boolean {
        val current = state.value
        if (current.binder != BinderState.ALIVE) return false
        if (current.permission == PermissionState.GRANTED) return false
        return try {
            Shizuku.requestPermission(REQUEST_CODE)
            true
        } catch (e: Throwable) {
            false
        }
    }

    private fun read(previous: ShizukuSnapshot): ShizukuSnapshot {
        val installed = isInstalled()
        val alive = try {
            Shizuku.pingBinder()
        } catch (e: Throwable) {
            false
        }
        if (!alive) {
            // A binder that was alive, or was already lost, is reported as lost. A never-connected service is not.
            val binder = if (previous.binder == BinderState.ALIVE || previous.binder == BinderState.DEAD) {
                BinderState.DEAD
            } else {
                BinderState.NOT_RUNNING
            }
            return ShizukuSnapshot(installed = installed, binder = binder)
        }

        val versionSupported = try {
            !Shizuku.isPreV11()
        } catch (e: Throwable) {
            null
        }
        val permission = try {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                PermissionState.GRANTED
            } else {
                PermissionState.DENIED
            }
        } catch (e: Throwable) {
            PermissionState.NOT_CHECKED
        }
        val uid = try {
            Shizuku.getUid()
        } catch (e: Throwable) {
            null
        }
        return ShizukuSnapshot(
            installed = installed,
            binder = BinderState.ALIVE,
            versionSupported = versionSupported,
            permission = permission,
            uid = uid,
        )
    }

    private fun isInstalled(): Boolean = try {
        packageManager.getApplicationInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        const val REQUEST_CODE = 7101
    }
}
