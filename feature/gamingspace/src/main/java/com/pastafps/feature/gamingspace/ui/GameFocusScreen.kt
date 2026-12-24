package com.pastafps.feature.gamingspace.ui

import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pastafps.core.designsystem.theme.PastaColors
import com.pastafps.core.model.AppIconProvider
import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.focus.BlockReason
import com.pastafps.core.model.focus.SettingKey
import com.pastafps.core.model.focus.SettingReport
import com.pastafps.core.model.focus.SettingValue
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.feature.gamingspace.R
import com.pastafps.feature.gamingspace.focus.GameFocusDependencies
import com.pastafps.feature.gamingspace.focus.GameFocusViewModel

/**
 * Game Focus: one game's saved settings, whether PASTA FPS can start it, and a launch button.
 * It states plainly which settings are applied and which are saved only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameFocusScreen(
    packageName: String,
    dependencies: GameFocusDependencies,
    iconProvider: AppIconProvider,
    onBack: () -> Unit,
    onOpenTurbo: (String) -> Unit,
) {
    val viewModel: GameFocusViewModel = viewModel(
        key = "game-focus-$packageName",
        factory = remember(packageName, dependencies) { GameFocusViewModel.factory(dependencies, packageName) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Re-check availability when returning from the launched game (or from system settings).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshAvailability()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHost = remember { SnackbarHostState() }
    val shownText = state.message?.let { messageText(it) }
    LaunchedEffect(state.message?.token) {
        shownText?.let { snackbarHost.showSnackbar(it) }
    }

    var editing by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = PastaColors.Black,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.gf_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.gf_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PastaColors.Black,
                    titleContentColor = PastaColors.TextPrimary,
                    navigationIconContentColor = PastaColors.TextPrimary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            val game = state.game
            when {
                !state.loaded -> CircularProgressIndicator(color = PastaColors.Red)
                game == null -> Text(
                    stringResource(R.string.gf_not_in_library),
                    color = PastaColors.TextSecondary,
                )
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(packageName = game.packageName, provider = iconProvider, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(game.label, style = MaterialTheme.typography.titleLarge, color = PastaColors.TextPrimary)
                            Text(game.packageName, style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    AvailabilityLine(state.availability)
                    Spacer(Modifier.height(8.dp))

                    state.sessionStartedAt?.let { startedAt ->
                        SessionNote(startedAt = startedAt, onDismiss = viewModel::dismissSessionNote)
                        Spacer(Modifier.height(8.dp))
                    }

                    Button(
                        onClick = viewModel::launch,
                        enabled = state.canLaunch,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
                    ) {
                        Text(stringResource(if (state.busy) R.string.gf_launching else R.string.gf_launch))
                    }

                    Spacer(Modifier.height(24.dp))
                    Text(
                        stringResource(R.string.gf_section_profile),
                        style = MaterialTheme.typography.titleMedium,
                        color = PastaColors.TextPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    state.report?.settings?.forEach { setting ->
                        SettingRow(setting)
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        stringResource(R.string.gf_device_summary, state.report?.deviceSettingsApplied ?: 0),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PastaColors.Warning,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.gf_no_device_changes),
                        style = MaterialTheme.typography.bodySmall,
                        color = PastaColors.TextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))

                    OutlinedButton(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.gf_edit_profile))
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onOpenTurbo(game.packageName) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Orange),
                    ) {
                        Text(stringResource(R.string.gf_open_turbo))
                    }
                }
            }
        }
    }

    // Removal stays in Gaming Space, where it has its confirmation dialog.
    val game = state.game
    if (editing && game != null) {
        GameProfileSheet(
            game = game,
            categories = state.categories,
            iconProvider = iconProvider,
            onSave = { profile: GameProfile ->
                viewModel.saveProfile(profile)
                editing = false
            },
            onRequestRemove = null,
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun AvailabilityLine(status: AppAvailability?) {
    val text = status?.let { availabilityText(it) } ?: stringResource(R.string.gf_status_checking)
    val color = when (status) {
        AppAvailability.AVAILABLE -> PastaColors.Success
        null -> PastaColors.TextSecondary
        else -> PastaColors.Warning
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

@Composable
private fun SessionNote(startedAt: Long, onDismiss: () -> Unit) {
    val relative = DateUtils.getRelativeTimeSpanString(
        startedAt,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.CharcoalRaised),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(R.string.gf_session_active, relative),
                style = MaterialTheme.typography.bodyMedium,
                color = PastaColors.TextPrimary,
            )
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.gf_session_dismiss)) }
        }
    }
}

@Composable
private fun SettingRow(setting: SettingReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(keyLabel(setting.key)),
                style = MaterialTheme.typography.titleMedium,
                color = PastaColors.TextPrimary,
            )
            Text(
                valueText(setting.value),
                style = MaterialTheme.typography.bodyMedium,
                color = PastaColors.TextPrimary,
            )
            Text(
                stringResource(if (setting.applied) R.string.gf_scope_app else R.string.gf_scope_device_pending),
                style = MaterialTheme.typography.labelMedium,
                color = if (setting.applied) PastaColors.Success else PastaColors.Warning,
            )
            setting.blockers.forEach { blocker ->
                Text(
                    stringResource(blockerLabel(blocker)),
                    style = MaterialTheme.typography.bodySmall,
                    color = PastaColors.TextSecondary,
                )
            }
        }
    }
}

private fun keyLabel(key: SettingKey): Int = when (key) {
    SettingKey.CATEGORY -> R.string.gf_key_category
    SettingKey.PERFORMANCE_MODE -> R.string.gf_key_mode
    SettingKey.NOTES -> R.string.gf_key_notes
}

private fun blockerLabel(blocker: BlockReason): Int = when (blocker) {
    BlockReason.NEEDS_GAME_TURBO_RUNTIME -> R.string.gf_blocker_runtime
    BlockReason.NEEDS_SUPPORTED_SYSTEM_CONTROL -> R.string.gf_blocker_system
}

@Composable
private fun valueText(value: SettingValue): String = when (value) {
    is SettingValue.Category -> value.name ?: stringResource(R.string.gs_no_category)
    is SettingValue.Mode -> modeLabel(value.mode)
    is SettingValue.Notes -> value.text.ifBlank { stringResource(R.string.gf_no_notes) }
}
