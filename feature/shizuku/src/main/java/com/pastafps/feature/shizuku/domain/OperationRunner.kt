package com.pastafps.feature.shizuku.domain

enum class RunFailure { NOT_CONNECTED, TIMEOUT, START_FAILED, ERROR }

sealed interface CommandOutcome {
    data class Completed(val exitCode: Int, val output: String, val truncated: Boolean) : CommandOutcome
    data class Failed(val reason: RunFailure) : CommandOutcome
}

/** Runs one fixed argument list through Shizuku. Implemented in platform/ShizukuProcessRunner. */
interface CommandRunner {
    suspend fun run(argv: List<String>, maxOutputBytes: Int, timeoutMs: Long): CommandOutcome
}

sealed interface OperationResult {
    data class Completed(val exitCode: Int, val output: String, val truncated: Boolean) : OperationResult
    data class Denied(val reason: DenyReason) : OperationResult
    data class Failed(val reason: RunFailure) : OperationResult
}

/**
 * Guard, then run, then audit. Failures never throw to the caller; each becomes a typed result.
 * The audit entry is written for every attempt, including denied ones.
 */
class ShizukuOperationRunner(
    private val commands: CommandRunner,
    private val audit: AuditLog,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun run(operationId: String, status: ConnectionStatus, identity: ShizukuIdentity): OperationResult {
        val operation = OperationRegistry.find(operationId)
        // An unknown id is never echoed into the audit log; it becomes a fixed label.
        val auditId = operation?.id ?: UNKNOWN_OPERATION_LABEL

        when (val decision = decideOperation(operation, status, identity)) {
            is OperationDecision.Denied -> {
                record(auditId, AuditOutcome.DENIED, identity, exitCode = null, outputBytes = 0)
                return OperationResult.Denied(decision.reason)
            }
            OperationDecision.Allowed -> Unit
        }
        val allowed = checkNotNull(operation)

        return when (val outcome = commands.run(allowed.argv, allowed.maxOutputBytes, allowed.timeoutMs)) {
            is CommandOutcome.Completed -> {
                val result = if (outcome.exitCode == 0) AuditOutcome.SUCCESS else AuditOutcome.FAILED
                record(auditId, result, identity, outcome.exitCode, outcome.output.toByteArray().size)
                OperationResult.Completed(outcome.exitCode, outcome.output, outcome.truncated)
            }
            is CommandOutcome.Failed -> {
                val result = if (outcome.reason == RunFailure.TIMEOUT) AuditOutcome.TIMEOUT else AuditOutcome.FAILED
                record(auditId, result, identity, exitCode = null, outputBytes = 0)
                OperationResult.Failed(outcome.reason)
            }
        }
    }

    private fun record(id: String, outcome: AuditOutcome, identity: ShizukuIdentity, exitCode: Int?, outputBytes: Int) {
        audit.record(
            AuditEntry(
                timeMillis = clock(),
                operationId = id,
                outcome = outcome,
                identity = identity,
                exitCode = exitCode,
                outputBytes = outputBytes,
            ),
        )
    }

    companion object {
        const val UNKNOWN_OPERATION_LABEL = "UNKNOWN_OPERATION"
    }
}
