package com.pastafps.feature.shizuku.service

import com.pastafps.feature.shizuku.domain.CommandOutcome
import com.pastafps.feature.shizuku.domain.RunFailure
import java.io.InputStream

/**
 * Shared, Android-free rules for the shell service: reply keys, limits, bounded reading, and the
 * mapping from a service reply to a domain outcome. Pure Kotlin so it can be unit tested.
 */
object ShellProtocol {
    const val KEY_ERROR = "error"
    const val KEY_EXIT_CODE = "exitCode"
    const val KEY_OUTPUT = "output"
    const val KEY_TRUNCATED = "truncated"
    const val KEY_TIMED_OUT = "timedOut"

    const val ERROR_NOT_ALLOWLISTED = "NOT_ALLOWLISTED"
    const val ERROR_INVALID_LIMITS = "INVALID_LIMITS"
    const val ERROR_START_FAILED = "START_FAILED"

    /** Hard ceilings enforced in the service, independent of what the caller asks for. */
    const val MAX_OUTPUT_BYTES_LIMIT = 65_536
    const val MAX_TIMEOUT_MS_LIMIT = 15_000L

    fun limitsAreValid(maxOutputBytes: Int, timeoutMs: Long): Boolean =
        maxOutputBytes in 1..MAX_OUTPUT_BYTES_LIMIT && timeoutMs in 1L..MAX_TIMEOUT_MS_LIMIT

    /** Reads at most [maxBytes]. Bytes past the limit are drained and discarded, and the result is marked truncated. */
    fun readBounded(stream: InputStream, maxBytes: Int): Pair<ByteArray, Boolean> {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var truncated = false
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            val room = maxBytes - out.size()
            if (room > 0) {
                val keep = minOf(read, room)
                out.write(buffer, 0, keep)
                if (read > room) truncated = true
            } else {
                truncated = true
            }
        }
        return out.toByteArray() to truncated
    }

    /** Maps a service reply to a domain outcome. An error key always wins over the other fields. */
    fun replyToOutcome(
        error: String?,
        exitCode: Int,
        output: String,
        truncated: Boolean,
        timedOut: Boolean,
    ): CommandOutcome = when {
        error == ERROR_START_FAILED -> CommandOutcome.Failed(RunFailure.START_FAILED)
        error != null -> CommandOutcome.Failed(RunFailure.ERROR)
        timedOut -> CommandOutcome.Failed(RunFailure.TIMEOUT)
        else -> CommandOutcome.Completed(exitCode, output, truncated)
    }
}
