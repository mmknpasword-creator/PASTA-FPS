package com.pastafps.feature.shizuku

import com.pastafps.feature.shizuku.domain.ConnectionStatus
import com.pastafps.feature.shizuku.domain.DenyReason
import com.pastafps.feature.shizuku.domain.OperationDecision
import com.pastafps.feature.shizuku.domain.OperationRegistry
import com.pastafps.feature.shizuku.domain.ShizukuIdentity
import com.pastafps.feature.shizuku.domain.decideOperation
import org.junit.Assert.assertEquals
import org.junit.Test

/** NOT RUN: no compiler available. */
class OperationGuardTest {

    private val op = OperationRegistry.find("read_battery_dump")

    @Test
    fun authorized_adb_connection_allows_a_read_only_operation() {
        assertEquals(
            OperationDecision.Allowed,
            decideOperation(op, ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL),
        )
    }

    @Test
    fun authorized_root_connection_also_allows_it() {
        assertEquals(
            OperationDecision.Allowed,
            decideOperation(op, ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ROOT),
        )
    }

    @Test
    fun not_installed_not_running_and_disconnected_all_deny_as_not_connected() {
        listOf(
            ConnectionStatus.SHIZUKU_NOT_INSTALLED,
            ConnectionStatus.NOT_RUNNING,
            ConnectionStatus.DISCONNECTED,
        ).forEach { status ->
            assertEquals(
                "status=$status",
                OperationDecision.Denied(DenyReason.NOT_CONNECTED),
                decideOperation(op, status, ShizukuIdentity.ADB_SHELL),
            )
        }
    }

    @Test
    fun connected_without_permission_is_denied() {
        assertEquals(
            OperationDecision.Denied(DenyReason.NO_PERMISSION),
            decideOperation(op, ConnectionStatus.CONNECTED_NO_PERMISSION, ShizukuIdentity.ADB_SHELL),
        )
    }

    @Test
    fun old_shizuku_versions_are_denied() {
        assertEquals(
            OperationDecision.Denied(DenyReason.UNSUPPORTED_VERSION),
            decideOperation(op, ConnectionStatus.UNSUPPORTED_VERSION, ShizukuIdentity.ADB_SHELL),
        )
    }

    @Test
    fun unknown_or_other_identity_is_denied_even_when_authorized() {
        assertEquals(
            OperationDecision.Denied(DenyReason.IDENTITY_UNVERIFIED),
            decideOperation(op, ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.UNKNOWN),
        )
        assertEquals(
            OperationDecision.Denied(DenyReason.IDENTITY_UNVERIFIED),
            decideOperation(op, ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.OTHER_UID),
        )
    }

    @Test
    fun a_missing_operation_is_never_allowed() {
        assertEquals(
            OperationDecision.Denied(DenyReason.NOT_ALLOWLISTED),
            decideOperation(null, ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL),
        )
    }
}
