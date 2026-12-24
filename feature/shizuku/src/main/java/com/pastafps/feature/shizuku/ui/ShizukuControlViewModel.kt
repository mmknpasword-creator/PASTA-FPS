package com.pastafps.feature.shizuku.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pastafps.feature.shizuku.domain.AuditEntry
import com.pastafps.feature.shizuku.domain.AuditLog
import com.pastafps.feature.shizuku.domain.ConnectionStatus
import com.pastafps.feature.shizuku.domain.OperationDecision
import com.pastafps.feature.shizuku.domain.OperationRegistry
import com.pastafps.feature.shizuku.domain.OperationResult
import com.pastafps.feature.shizuku.domain.ShizukuIdentity
import com.pastafps.feature.shizuku.domain.ShizukuOperation
import com.pastafps.feature.shizuku.domain.ShizukuOperationRunner
import com.pastafps.feature.shizuku.domain.ShizukuSnapshot
import com.pastafps.feature.shizuku.domain.classifyUid
import com.pastafps.feature.shizuku.domain.decideOperation
import com.pastafps.feature.shizuku.domain.resolveConnectionStatus
import com.pastafps.feature.shizuku.platform.ShizukuMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OperationRow(val operation: ShizukuOperation, val decision: OperationDecision)

data class ShizukuUiState(
    val snapshot: ShizukuSnapshot,
    val status: ConnectionStatus,
    val identity: ShizukuIdentity,
    val operations: List<OperationRow>,
    val runningId: String?,
    val lastOperationId: String?,
    val lastResult: OperationResult?,
    val audit: List<AuditEntry>,
)

/**
 * State for the Shizuku Control screen. Starts and stops the monitor with the screen, so nothing
 * listens while the screen is closed. Requesting permission happens only through [requestPermission].
 */
class ShizukuControlViewModel(
    private val monitor: ShizukuMonitor,
    private val runner: ShizukuOperationRunner,
    audit: AuditLog,
) : ViewModel() {

    private val running = MutableStateFlow<String?>(null)
    private val last = MutableStateFlow<Pair<String, OperationResult>?>(null)

    val uiState: StateFlow<ShizukuUiState> = combine(
        monitor.snapshot,
        running,
        last,
        audit.entries,
    ) { snapshot, runningId, lastPair, entries ->
        buildState(snapshot, runningId, lastPair, entries)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        buildState(ShizukuSnapshot(), null, null, emptyList()),
    )

    fun start() = monitor.start()

    fun stop() = monitor.stop()

    fun refresh() = monitor.refresh()

    fun requestPermission() {
        monitor.requestPermission()
    }

    fun runOperation(operationId: String) {
        if (running.value != null) return
        viewModelScope.launch {
            running.value = operationId
            val snapshot = monitor.snapshot.value
            val result = runner.run(
                operationId = operationId,
                status = resolveConnectionStatus(snapshot),
                identity = classifyUid(snapshot.uid),
            )
            last.value = operationId to result
            running.value = null
        }
    }

    private fun buildState(
        snapshot: ShizukuSnapshot,
        runningId: String?,
        lastPair: Pair<String, OperationResult>?,
        entries: List<AuditEntry>,
    ): ShizukuUiState {
        val status = resolveConnectionStatus(snapshot)
        val identity = classifyUid(snapshot.uid)
        return ShizukuUiState(
            snapshot = snapshot,
            status = status,
            identity = identity,
            operations = OperationRegistry.operations.map { op ->
                OperationRow(op, decideOperation(op, status, identity))
            },
            runningId = runningId,
            lastOperationId = lastPair?.first,
            lastResult = lastPair?.second,
            audit = entries.takeLast(AUDIT_ROWS_SHOWN).reversed(),
        )
    }

    companion object {
        const val AUDIT_ROWS_SHOWN = 10

        fun factory(
            monitor: ShizukuMonitor,
            runner: ShizukuOperationRunner,
            audit: AuditLog,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ShizukuControlViewModel(monitor, runner, audit) as T
        }
    }
}
