package com.pastafps.core.common

/**
 * Status vocabulary required by the PASTA FPS Permission Center and every feature
 * that can be unavailable. Every state the UI shows must come from this enum.
 */
enum class FeatureStatus {
    GRANTED,
    NOT_GRANTED,
    OPTIONAL,
    UNAVAILABLE,
    REQUIRES_SHIZUKU,
    REQUIRES_ROOT,
    UNSUPPORTED_ON_THIS_DEVICE,
}

/** Typed reason a feature cannot run. Mirrors [FeatureStatus] where a status applies. */
sealed interface UnavailableReason {
    val status: FeatureStatus

    data class PermissionMissing(val permission: String) : UnavailableReason {
        override val status = FeatureStatus.NOT_GRANTED
    }
    data class NeedsShizuku(val operation: String) : UnavailableReason {
        override val status = FeatureStatus.REQUIRES_SHIZUKU
    }
    data class NeedsRoot(val operation: String) : UnavailableReason {
        override val status = FeatureStatus.REQUIRES_ROOT
    }
    data class UnsupportedOnDevice(val detail: String) : UnavailableReason {
        override val status = FeatureStatus.UNSUPPORTED_ON_THIS_DEVICE
    }
    data class NotAvailable(val detail: String) : UnavailableReason {
        override val status = FeatureStatus.UNAVAILABLE
    }
}
