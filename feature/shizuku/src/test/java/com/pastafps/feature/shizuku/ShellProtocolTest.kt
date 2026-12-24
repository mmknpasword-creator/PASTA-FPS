package com.pastafps.feature.shizuku

import com.pastafps.feature.shizuku.domain.CommandOutcome
import com.pastafps.feature.shizuku.domain.RunFailure
import com.pastafps.feature.shizuku.service.ShellProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

/** NOT RUN: no compiler or test runner has executed. Covers limits, bounded output and reply mapping. */
class ShellProtocolTest {

    @Test
    fun limits_accept_values_inside_the_ceilings() {
        assertTrue(ShellProtocol.limitsAreValid(512, 5_000L))
        assertTrue(ShellProtocol.limitsAreValid(ShellProtocol.MAX_OUTPUT_BYTES_LIMIT, ShellProtocol.MAX_TIMEOUT_MS_LIMIT))
    }

    @Test
    fun limits_reject_zero_negative_and_over_ceiling_values() {
        assertFalse(ShellProtocol.limitsAreValid(0, 5_000L))
        assertFalse(ShellProtocol.limitsAreValid(-1, 5_000L))
        assertFalse(ShellProtocol.limitsAreValid(ShellProtocol.MAX_OUTPUT_BYTES_LIMIT + 1, 5_000L))
        assertFalse(ShellProtocol.limitsAreValid(512, 0L))
        assertFalse(ShellProtocol.limitsAreValid(512, ShellProtocol.MAX_TIMEOUT_MS_LIMIT + 1))
    }

    @Test
    fun readBounded_keeps_everything_when_under_the_limit() {
        val (bytes, truncated) = ShellProtocol.readBounded(ByteArrayInputStream("hello".toByteArray()), 10)
        assertEquals("hello", String(bytes, Charsets.UTF_8))
        assertFalse(truncated)
    }

    @Test
    fun readBounded_cuts_at_the_limit_and_marks_truncated() {
        val (bytes, truncated) = ShellProtocol.readBounded(ByteArrayInputStream("0123456789".toByteArray()), 4)
        assertEquals("0123", String(bytes, Charsets.UTF_8))
        assertTrue(truncated)
    }

    @Test
    fun readBounded_drains_the_whole_stream_even_after_the_limit() {
        // Drains the rest, so the writer never blocks. Only the first bytes are kept.
        val big = ByteArray(100_000) { 'x'.code.toByte() }
        val (bytes, truncated) = ShellProtocol.readBounded(ByteArrayInputStream(big), 8)
        assertEquals(8, bytes.size)
        assertTrue(truncated)
    }

    @Test
    fun error_key_wins_and_start_failure_is_typed() {
        assertEquals(
            CommandOutcome.Failed(RunFailure.START_FAILED),
            ShellProtocol.replyToOutcome(ShellProtocol.ERROR_START_FAILED, 0, "", false, false),
        )
    }

    @Test
    fun not_allowlisted_and_invalid_limit_errors_become_a_generic_failure() {
        assertEquals(
            CommandOutcome.Failed(RunFailure.ERROR),
            ShellProtocol.replyToOutcome(ShellProtocol.ERROR_NOT_ALLOWLISTED, 0, "", false, false),
        )
        assertEquals(
            CommandOutcome.Failed(RunFailure.ERROR),
            ShellProtocol.replyToOutcome(ShellProtocol.ERROR_INVALID_LIMITS, 0, "", false, false),
        )
    }

    @Test
    fun timeout_is_reported_as_timeout() {
        assertEquals(
            CommandOutcome.Failed(RunFailure.TIMEOUT),
            ShellProtocol.replyToOutcome(null, 0, "", false, true),
        )
    }

    @Test
    fun completed_reply_keeps_exit_code_output_and_truncation() {
        assertEquals(
            CommandOutcome.Completed(1, "text", true),
            ShellProtocol.replyToOutcome(null, 1, "text", true, false),
        )
    }
}
