package com.pastafps.feature.shizuku.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.pastafps.core.designsystem.theme.PastaColors
import com.pastafps.feature.shizuku.R
import com.pastafps.feature.shizuku.domain.AuditOutcome
import com.pastafps.feature.shizuku.domain.BinderState
import com.pastafps.feature.shizuku.domain.ConnectionStatus
import com.pastafps.feature.shizuku.domain.DenyReason
import com.pastafps.feature.shizuku.domain.OperationDecision
import com.pastafps.feature.shizuku.domain.OperationResult
import com.pastafps.feature.shizuku.domain.PermissionState
import com.pastafps.feature.shizuku.domain.RunFailure
import com.pastafps.feature.shizuku.domain.ShizukuIdentity
import com.pastafps.feature.shizuku.platform.ShizukuMonitor
import java.util.Date

private const val SHIZUKU_GUIDE_URL = "https://shizuku.rikka.app/guide/setup/"

/**
 * Shizuku Control. Optional: PASTA FPS works without it. Shizuku authorization is requested only by
 * the explicit button below, never on launch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShizukuControlScreen(viewModel: ShizukuControlViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        containerColor = PastaColors.Black,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sz_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.sz_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PastaColors.Black,
                    titleContentColor = PastaColors.TextPrimary,
                    navigationIconContentColor = PastaColors.TextPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.sz_intro), style = MaterialTheme.typography.bodyMedium, color = PastaColors.TextSecondary)

            StatusCard(state)
            ActionsCard(state, context, onCheck = viewModel::refresh, onRequest = viewModel::requestPermission)
            SetupCard()

            Text(stringResource(R.string.sz_section_ops), style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
            state.operations.forEach { row ->
                OperationCard(
                    row = row,
                    running = state.runningId != null,
                    isRunning = state.runningId == row.operation.id,
                    onRun = { viewModel.runOperation(row.operation.id) },
                )
            }

            state.lastResult?.let { result ->
                ResultCard(state.lastOperationId ?: "", result)
            }

            Text(stringResource(R.string.sz_section_audit), style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
            AuditCard(state.audit)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusCard(state: ShizukuUiState) {
    Card(colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.sz_section_status), style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
            StatusRow(stringResource(R.string.sz_row_app), stringResource(if (state.snapshot.installed) R.string.sz_app_installed else R.string.sz_app_missing))
            StatusRow(stringResource(R.string.sz_row_service), stringResource(binderText(state.snapshot.binder)))
            StatusRow(stringResource(R.string.sz_row_connection), stringResource(statusText(state.status)))
            StatusRow(stringResource(R.string.sz_row_permission), stringResource(permissionText(state.snapshot.permission)))
            StatusRow(stringResource(R.string.sz_row_identity), stringResource(identityText(state.identity)))
            if (state.snapshot.versionSupported == false) {
                Text(stringResource(R.string.sz_version_too_old), color = PastaColors.Warning, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = PastaColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = PastaColors.TextPrimary)
    }
}

@Composable
private fun ActionsCard(
    state: ShizukuUiState,
    context: Context,
    onCheck: () -> Unit,
    onRequest: () -> Unit,
) {
    val canRequest = state.snapshot.binder == BinderState.ALIVE &&
        state.snapshot.permission != PermissionState.GRANTED
    Card(colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCheck, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.sz_check))
            }
            Button(
                onClick = onRequest,
                enabled = canRequest,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
            ) {
                Text(stringResource(R.string.sz_request))
            }
            if (!canRequest) {
                Text(stringResource(R.string.sz_request_hint), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
            }
            if (state.snapshot.installed) {
                OutlinedButton(
                    onClick = { openShizukuApp(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.sz_open_shizuku)) }
            }
            TextButton(
                onClick = { openUrl(context, SHIZUKU_GUIDE_URL) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.sz_open_guide)) }
            Text(stringResource(R.string.sz_revoke_note), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
        }
    }
}

@Composable
private fun SetupCard() {
    Card(colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.sz_section_setup), style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
            listOf(
                R.string.sz_setup_1, R.string.sz_setup_2, R.string.sz_setup_3,
                R.string.sz_setup_4, R.string.sz_setup_5, R.string.sz_setup_6,
            ).forEachIndexed { index, res ->
                Text("${index + 1}. ${stringResource(res)}", style = MaterialTheme.typography.bodySmall, color = PastaColors.TextPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.sz_setup_reboot), style = MaterialTheme.typography.bodySmall, color = PastaColors.Warning)
            Text(stringResource(R.string.sz_setup_identity), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
        }
    }
}

@Composable
private fun OperationCard(row: OperationRow, running: Boolean, isRunning: Boolean, onRun: () -> Unit) {
    val op = row.operation
    Card(colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(operationTitle(op.id)), style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
            Text(stringResource(operationDescription(op.id)), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
            Text(stringResource(R.string.sz_op_requirements), style = MaterialTheme.typography.labelSmall, color = PastaColors.TextSecondary)
            Text(stringResource(R.string.sz_op_compat, stringResource(operationCompat(op.id))), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextPrimary)
            Text(stringResource(R.string.sz_op_risks, stringResource(operationRisks(op.id))), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextPrimary)
            Text(stringResource(R.string.sz_op_reversibility, stringResource(R.string.sz_rev_read_only)), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextPrimary)
            Text(stringResource(R.string.sz_op_expected, stringResource(operationExpected(op.id))), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextPrimary)

            Spacer(Modifier.height(6.dp))
            when (val decision = row.decision) {
                is OperationDecision.Allowed -> Button(
                    onClick = onRun,
                    enabled = !running,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
                ) {
                    Text(stringResource(if (isRunning) R.string.sz_running else R.string.sz_run))
                }
                is OperationDecision.Denied -> Text(
                    stringResource(denyText(decision.reason)),
                    style = MaterialTheme.typography.bodySmall,
                    color = PastaColors.Warning,
                )
            }
        }
    }
}

@Composable
private fun ResultCard(operationId: String, result: OperationResult) {
    Card(colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.sz_section_result), style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
            Text(operationId, style = MaterialTheme.typography.labelSmall, color = PastaColors.TextSecondary)
            when (result) {
                is OperationResult.Completed -> {
                    Text(stringResource(R.string.sz_result_exit, result.exitCode), color = PastaColors.TextPrimary)
                    if (result.truncated) {
                        Text(stringResource(R.string.sz_result_truncated), color = PastaColors.Warning, style = MaterialTheme.typography.bodySmall)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .background(PastaColors.Black)
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                    ) {
                        Text(
                            text = result.output.ifBlank { "-" },
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = PastaColors.TextPrimary,
                        )
                    }
                    Text(stringResource(R.string.sz_output_not_stored), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
                }
                is OperationResult.Denied -> Text(stringResource(denyText(result.reason)), color = PastaColors.Warning)
                is OperationResult.Failed -> Text(stringResource(runFailureText(result.reason)), color = PastaColors.Warning)
            }
        }
    }
}

@Composable
private fun AuditCard(entries: List<com.pastafps.feature.shizuku.domain.AuditEntry>) {
    Card(colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (entries.isEmpty()) {
                Text(stringResource(R.string.sz_no_audit), color = PastaColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
            entries.forEach { entry ->
                val time = DateFormat.getTimeFormat(LocalContext.current).format(Date(entry.timeMillis))
                Text(
                    stringResource(R.string.sz_audit_row, time, entry.operationId, stringResource(outcomeText(entry.outcome)), entry.outputBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = PastaColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---- text mapping ---------------------------------------------------------

private fun binderText(state: BinderState): Int = when (state) {
    BinderState.UNKNOWN, BinderState.NOT_RUNNING -> R.string.sz_binder_not_running
    BinderState.ALIVE -> R.string.sz_binder_alive
    BinderState.DEAD -> R.string.sz_binder_dead
}

private fun statusText(status: ConnectionStatus): Int = when (status) {
    ConnectionStatus.SHIZUKU_NOT_INSTALLED -> R.string.sz_status_not_installed
    ConnectionStatus.NOT_RUNNING -> R.string.sz_status_not_running
    ConnectionStatus.UNSUPPORTED_VERSION -> R.string.sz_status_unsupported
    ConnectionStatus.DISCONNECTED -> R.string.sz_status_disconnected
    ConnectionStatus.CONNECTED_NO_PERMISSION -> R.string.sz_status_no_permission
    ConnectionStatus.CONNECTED_AUTHORIZED -> R.string.sz_status_authorized
}

private fun permissionText(state: PermissionState): Int = when (state) {
    PermissionState.GRANTED -> R.string.sz_perm_granted
    PermissionState.DENIED -> R.string.sz_perm_denied
    PermissionState.NOT_CHECKED -> R.string.sz_perm_not_checked
}

/** ADB shell and root are different things. ADB is never labeled as root. */
private fun identityText(identity: ShizukuIdentity): Int = when (identity) {
    ShizukuIdentity.ADB_SHELL -> R.string.sz_identity_adb
    ShizukuIdentity.ROOT -> R.string.sz_identity_root
    ShizukuIdentity.OTHER_UID -> R.string.sz_identity_other
    ShizukuIdentity.UNKNOWN -> R.string.sz_identity_unknown
}

private fun denyText(reason: DenyReason): Int = when (reason) {
    DenyReason.NOT_ALLOWLISTED -> R.string.sz_deny_not_allowlisted
    DenyReason.NOT_CONNECTED -> R.string.sz_deny_not_connected
    DenyReason.NO_PERMISSION -> R.string.sz_deny_no_permission
    DenyReason.UNSUPPORTED_VERSION -> R.string.sz_deny_unsupported_version
    DenyReason.IDENTITY_UNVERIFIED -> R.string.sz_deny_identity
}

private fun runFailureText(reason: RunFailure): Int = when (reason) {
    RunFailure.NOT_CONNECTED -> R.string.sz_deny_not_connected
    RunFailure.TIMEOUT -> R.string.sz_result_failed_timeout
    RunFailure.START_FAILED -> R.string.sz_result_failed_start
    RunFailure.ERROR -> R.string.sz_result_failed_error
}

private fun outcomeText(outcome: AuditOutcome): Int = when (outcome) {
    AuditOutcome.SUCCESS -> R.string.sz_outcome_success
    AuditOutcome.FAILED -> R.string.sz_outcome_failed
    AuditOutcome.DENIED -> R.string.sz_outcome_denied
    AuditOutcome.TIMEOUT -> R.string.sz_outcome_timeout
}

private fun operationTitle(id: String): Int = when (id) {
    "read_identity" -> R.string.sz_op_identity_title
    "read_thermal_dump" -> R.string.sz_op_thermal_title
    else -> R.string.sz_op_battery_title
}

private fun operationDescription(id: String): Int = when (id) {
    "read_identity" -> R.string.sz_op_identity_desc
    "read_thermal_dump" -> R.string.sz_op_thermal_desc
    else -> R.string.sz_op_battery_desc
}

private fun operationCompat(id: String): Int = when (id) {
    "read_identity" -> R.string.sz_op_identity_compat
    "read_thermal_dump" -> R.string.sz_op_thermal_compat
    else -> R.string.sz_op_battery_compat
}

private fun operationRisks(id: String): Int = when (id) {
    "read_identity" -> R.string.sz_op_identity_risks
    else -> R.string.sz_op_dump_risks
}

private fun operationExpected(id: String): Int = when (id) {
    "read_identity" -> R.string.sz_op_identity_expected
    "read_thermal_dump" -> R.string.sz_op_thermal_expected
    else -> R.string.sz_op_battery_expected
}

// ---- actions --------------------------------------------------------------

/** Opens the installed Shizuku app. Only available when it is installed. */
private fun openShizukuApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(ShizukuMonitor.SHIZUKU_PACKAGE) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
