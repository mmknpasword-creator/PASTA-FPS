package com.pastafps.core.model

import com.pastafps.core.common.AppResult
import com.pastafps.core.common.UnavailableReason

/** Stable machine-readable failure codes. The UI maps these to localized messages. */
object FailureCodes {
    const val INVALID_INPUT = "INVALID_INPUT"
    const val DATABASE = "DATABASE"
    const val CATEGORY_DUPLICATE = "CATEGORY_DUPLICATE"
    const val NOT_VISIBLE = "NOT_VISIBLE"
    const val LAUNCH_FAILED = "LAUNCH_FAILED"
}

fun dbFailure(code: String): AppResult.Failure =
    AppResult.Failure(UnavailableReason.NotAvailable(code))

/** Returns the failure code carried in a [AppResult.Failure], or null if none. */
fun AppResult.Failure.code(): String? =
    (reason as? UnavailableReason.NotAvailable)?.detail
