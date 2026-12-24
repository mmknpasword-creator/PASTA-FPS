package com.pastafps.feature.shizuku.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AuditOutcome { SUCCESS, FAILED, DENIED, TIMEOUT }

/**
 * One operation attempt. Deliberately holds no command output and no user input:
 * only the allowlisted operation id, the outcome, the identity, and the output size.
 */
data class AuditEntry(
    val timeMillis: Long,
    val operationId: String,
    val outcome: AuditOutcome,
    val identity: ShizukuIdentity,
    val exitCode: Int?,
    val outputBytes: Int,
)

interface AuditLog {
    val entries: StateFlow<List<AuditEntry>>
    fun record(entry: AuditEntry)
}

/** In-memory log with a fixed size. Nothing is written to disk. Clears when the process ends. */
class BoundedAuditLog(private val capacity: Int = 50) : AuditLog {
    init {
        require(capacity > 0) { "capacity must be positive" }
    }

    private val state = MutableStateFlow<List<AuditEntry>>(emptyList())
    override val entries: StateFlow<List<AuditEntry>> = state.asStateFlow()

    @Synchronized
    override fun record(entry: AuditEntry) {
        val next = state.value + entry
        state.value = if (next.size > capacity) next.takeLast(capacity) else next
    }
}
