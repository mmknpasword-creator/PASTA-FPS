package com.pastafps.feature.shizuku.domain

enum class DenyReason {
    NOT_ALLOWLISTED,
    NOT_CONNECTED,
    NO_PERMISSION,
    UNSUPPORTED_VERSION,
    IDENTITY_UNVERIFIED,
}

sealed interface OperationDecision {
    data object Allowed : OperationDecision
    data class Denied(val reason: DenyReason) : OperationDecision
}

/**
 * Decides whether an operation may run. Checked in this order: allowlist, connection, version,
 * permission, identity. Every check must pass before a command is sent to Shizuku.
 */
fun decideOperation(
    operation: ShizukuOperation?,
    status: ConnectionStatus,
    identity: ShizukuIdentity,
): OperationDecision {
    if (operation == null || !OperationRegistry.isAllowedArgv(operation.argv)) {
        return OperationDecision.Denied(DenyReason.NOT_ALLOWLISTED)
    }
    return when (status) {
        ConnectionStatus.SHIZUKU_NOT_INSTALLED,
        ConnectionStatus.NOT_RUNNING,
        ConnectionStatus.DISCONNECTED -> OperationDecision.Denied(DenyReason.NOT_CONNECTED)
        ConnectionStatus.UNSUPPORTED_VERSION -> OperationDecision.Denied(DenyReason.UNSUPPORTED_VERSION)
        ConnectionStatus.CONNECTED_NO_PERMISSION -> OperationDecision.Denied(DenyReason.NO_PERMISSION)
        ConnectionStatus.CONNECTED_AUTHORIZED -> when (identity) {
            ShizukuIdentity.ADB_SHELL, ShizukuIdentity.ROOT -> OperationDecision.Allowed
            ShizukuIdentity.OTHER_UID, ShizukuIdentity.UNKNOWN -> OperationDecision.Denied(DenyReason.IDENTITY_UNVERIFIED)
        }
    }
}
