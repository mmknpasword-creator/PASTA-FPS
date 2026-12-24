package com.pastafps.feature.shizuku

import com.pastafps.feature.shizuku.domain.BinderState
import com.pastafps.feature.shizuku.domain.ConnectionStatus
import com.pastafps.feature.shizuku.domain.PermissionState
import com.pastafps.feature.shizuku.domain.ShizukuSnapshot
import com.pastafps.feature.shizuku.domain.resolveConnectionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/** NOT RUN: no compiler available. Covers service, binder, version and permission states. */
class ConnectionStatusTest {

    @Test
    fun not_installed_wins_over_everything() {
        val s = ShizukuSnapshot(installed = false, binder = BinderState.ALIVE, versionSupported = true, permission = PermissionState.GRANTED)
        assertEquals(ConnectionStatus.SHIZUKU_NOT_INSTALLED, resolveConnectionStatus(s))
    }

    @Test
    fun installed_but_never_connected_is_not_running() {
        assertEquals(ConnectionStatus.NOT_RUNNING, resolveConnectionStatus(ShizukuSnapshot(installed = true)))
        assertEquals(
            ConnectionStatus.NOT_RUNNING,
            resolveConnectionStatus(ShizukuSnapshot(installed = true, binder = BinderState.NOT_RUNNING)),
        )
    }

    @Test
    fun lost_binder_is_reported_as_disconnected_not_as_never_started() {
        val s = ShizukuSnapshot(installed = true, binder = BinderState.DEAD, permission = PermissionState.GRANTED)
        assertEquals(ConnectionStatus.DISCONNECTED, resolveConnectionStatus(s))
    }

    @Test
    fun versions_before_v11_are_unsupported() {
        val s = ShizukuSnapshot(installed = true, binder = BinderState.ALIVE, versionSupported = false)
        assertEquals(ConnectionStatus.UNSUPPORTED_VERSION, resolveConnectionStatus(s))
    }

    @Test
    fun connected_without_permission_is_not_authorized() {
        val s = ShizukuSnapshot(installed = true, binder = BinderState.ALIVE, versionSupported = true, permission = PermissionState.DENIED)
        assertEquals(ConnectionStatus.CONNECTED_NO_PERMISSION, resolveConnectionStatus(s))
    }

    @Test
    fun connected_and_granted_is_authorized() {
        val s = ShizukuSnapshot(installed = true, binder = BinderState.ALIVE, versionSupported = true, permission = PermissionState.GRANTED)
        assertEquals(ConnectionStatus.CONNECTED_AUTHORIZED, resolveConnectionStatus(s))
    }

    @Test
    fun unknown_version_does_not_block_a_connected_permitted_state() {
        val s = ShizukuSnapshot(installed = true, binder = BinderState.ALIVE, versionSupported = null, permission = PermissionState.GRANTED)
        assertEquals(ConnectionStatus.CONNECTED_AUTHORIZED, resolveConnectionStatus(s))
    }
}
