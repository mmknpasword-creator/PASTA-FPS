package com.pastafps.feature.shizuku.domain

/** Binder connection as observed by the app. NOT_RUNNING means never connected; DEAD means it was lost. */
enum class BinderState { UNKNOWN, NOT_RUNNING, ALIVE, DEAD }

enum class PermissionState { NOT_CHECKED, GRANTED, DENIED }

/** Everything the app can observe about Shizuku at one moment. */
data class ShizukuSnapshot(
    val installed: Boolean = false,
    val binder: BinderState = BinderState.UNKNOWN,
    /** Null when the version could not be read. False means too old (before v11). */
    val versionSupported: Boolean? = null,
    val permission: PermissionState = PermissionState.NOT_CHECKED,
    val uid: Int? = null,
)

enum class ConnectionStatus {
    SHIZUKU_NOT_INSTALLED,
    NOT_RUNNING,
    UNSUPPORTED_VERSION,
    DISCONNECTED,
    CONNECTED_NO_PERMISSION,
    CONNECTED_AUTHORIZED,
}

/** Pure rule. Order matters: installation first, then binder, then version, then permission. */
fun resolveConnectionStatus(snapshot: ShizukuSnapshot): ConnectionStatus = when {
    !snapshot.installed -> ConnectionStatus.SHIZUKU_NOT_INSTALLED
    snapshot.binder == BinderState.DEAD -> ConnectionStatus.DISCONNECTED
    snapshot.binder == BinderState.UNKNOWN || snapshot.binder == BinderState.NOT_RUNNING -> ConnectionStatus.NOT_RUNNING
    snapshot.versionSupported == false -> ConnectionStatus.UNSUPPORTED_VERSION
    snapshot.permission == PermissionState.GRANTED -> ConnectionStatus.CONNECTED_AUTHORIZED
    else -> ConnectionStatus.CONNECTED_NO_PERMISSION
}
