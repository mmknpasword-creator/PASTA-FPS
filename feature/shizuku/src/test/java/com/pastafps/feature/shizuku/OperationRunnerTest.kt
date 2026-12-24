package com.pastafps.feature.shizuku

import com.pastafps.feature.shizuku.domain.AuditOutcome
import com.pastafps.feature.shizuku.domain.BoundedAuditLog
import com.pastafps.feature.shizuku.domain.CommandOutcome
import com.pastafps.feature.shizuku.domain.CommandRunner
import com.pastafps.feature.shizuku.domain.ConnectionStatus
import com.pastafps.feature.shizuku.domain.DenyReason
import com.pastafps.feature.shizuku.domain.OperationRegistry
import com.pastafps.feature.shizuku.domain.OperationResult
import com.pastafps.feature.shizuku.domain.RunFailure
import com.pastafps.feature.shizuku.domain.ShizukuIdentity
import com.pastafps.feature.shizuku.domain.ShizukuOperationRunner
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** NOT RUN: no compiler available. Failure handling and audit behavior. */
class OperationRunnerTest {

    private class FakeCommands(var outcome: CommandOutcome = CommandOutcome.Completed(0, "ok", false)) : CommandRunner {
        val calls = mutableListOf<List<String>>()
        override suspend fun run(argv: List<String>, maxOutputBytes: Int, timeoutMs: Long): CommandOutcome {
            calls += argv
            return outcome
        }
    }

    private fun runner(commands: CommandRunner, audit: BoundedAuditLog) =
        ShizukuOperationRunner(commands, audit, clock = { 77L })

    @Test
    fun denied_when_not_connected_never_reaches_the_command_runner() {
        val commands = FakeCommands()
        val audit = BoundedAuditLog()
        val result = runBlocking {
            runner(commands, audit).run("read_identity", ConnectionStatus.NOT_RUNNING, ShizukuIdentity.ADB_SHELL)
        }
        assertEquals(OperationResult.Denied(DenyReason.NOT_CONNECTED), result)
        assertTrue(commands.calls.isEmpty())
        assertEquals(AuditOutcome.DENIED, audit.entries.value.single().outcome)
    }

    @Test
    fun denied_without_permission() {
        val commands = FakeCommands()
        val result = runBlocking {
            runner(commands, BoundedAuditLog()).run("read_identity", ConnectionStatus.CONNECTED_NO_PERMISSION, ShizukuIdentity.ADB_SHELL)
        }
        assertEquals(OperationResult.Denied(DenyReason.NO_PERMISSION), result)
        assertTrue(commands.calls.isEmpty())
    }

    @Test
    fun unknown_operation_is_denied_and_its_id_is_not_logged_verbatim() {
        val commands = FakeCommands()
        val audit = BoundedAuditLog()
        val injected = "run; rm -rf /"
        val result = runBlocking {
            runner(commands, audit).run(injected, ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL)
        }
        assertEquals(OperationResult.Denied(DenyReason.NOT_ALLOWLISTED), result)
        assertTrue(commands.calls.isEmpty())
        val entry = audit.entries.value.single()
        assertEquals(ShizukuOperationRunner.UNKNOWN_OPERATION_LABEL, entry.operationId)
    }

    @Test
    fun authorized_run_sends_exactly_the_reviewed_argument_list() {
        val commands = FakeCommands(CommandOutcome.Completed(0, "uid=2000(shell)", false))
        val result = runBlocking {
            runner(commands, BoundedAuditLog()).run("read_identity", ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL)
        }
        assertEquals(listOf(OperationRegistry.find("read_identity")!!.argv), commands.calls)
        assertEquals(OperationResult.Completed(0, "uid=2000(shell)", false), result)
    }

    @Test
    fun audit_entry_records_size_but_never_output_text() {
        val audit = BoundedAuditLog()
        val secret = "SERIAL-ABC-123"
        runBlocking {
            runner(FakeCommands(CommandOutcome.Completed(0, secret, false)), audit)
                .run("read_identity", ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL)
        }
        val entry = audit.entries.value.single()
        assertEquals(secret.length, entry.outputBytes)
        assertEquals(77L, entry.timeMillis)
        assertTrue(!entry.toString().contains(secret))
    }

    @Test
    fun timeout_is_reported_as_timeout_and_audited_as_timeout() {
        val audit = BoundedAuditLog()
        val result = runBlocking {
            runner(FakeCommands(CommandOutcome.Failed(RunFailure.TIMEOUT)), audit)
                .run("read_thermal_dump", ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL)
        }
        assertEquals(OperationResult.Failed(RunFailure.TIMEOUT), result)
        assertEquals(AuditOutcome.TIMEOUT, audit.entries.value.single().outcome)
    }

    @Test
    fun start_failure_is_a_typed_failure_not_an_exception() {
        val result = runBlocking {
            runner(FakeCommands(CommandOutcome.Failed(RunFailure.START_FAILED)), BoundedAuditLog())
                .run("read_battery_dump", ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL)
        }
        assertEquals(OperationResult.Failed(RunFailure.START_FAILED), result)
    }

    @Test
    fun non_zero_exit_is_completed_with_its_code_and_audited_as_failed() {
        val audit = BoundedAuditLog()
        val result = runBlocking {
            runner(FakeCommands(CommandOutcome.Completed(1, "", false)), audit)
                .run("read_identity", ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.ADB_SHELL)
        }
        assertEquals(OperationResult.Completed(1, "", false), result)
        assertEquals(AuditOutcome.FAILED, audit.entries.value.single().outcome)
    }

    @Test
    fun other_uid_is_denied_even_if_the_connection_is_authorized() {
        val commands = FakeCommands()
        val result = runBlocking {
            runner(commands, BoundedAuditLog()).run("read_identity", ConnectionStatus.CONNECTED_AUTHORIZED, ShizukuIdentity.OTHER_UID)
        }
        assertEquals(OperationResult.Denied(DenyReason.IDENTITY_UNVERIFIED), result)
        assertTrue(commands.calls.isEmpty())
    }

    @Test
    fun audit_log_keeps_only_the_most_recent_entries() {
        val audit = BoundedAuditLog(capacity = 2)
        val r = runner(FakeCommands(), audit)
        runBlocking {
            repeat(3) { r.run("read_identity", ConnectionStatus.NOT_RUNNING, ShizukuIdentity.UNKNOWN) }
        }
        assertEquals(2, audit.entries.value.size)
    }
}
