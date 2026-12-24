package com.pastafps.core.common

/**
 * Uniform result type used across modules. Errors carry a typed reason so the UI can
 * show a clear explanation instead of crashing or showing a generic failure.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val reason: UnavailableReason, val detail: String? = null) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}
