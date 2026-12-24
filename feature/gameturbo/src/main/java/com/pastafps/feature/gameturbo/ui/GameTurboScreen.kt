package com.pastafps.feature.gameturbo.ui

import android.content.ActivityNotFoundException
import android.app.Activity
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pastafps.core.designsystem.theme.PastaColors
import com.pastafps.core.model.AppIconProvider
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.focus.FocusReport
import com.pastafps.core.model.focus.SettingKey
import com.pastafps.core.model.focus.SettingValue
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.launch.LaunchOutcome
import com.pastafps.core.model.metrics.DeviceSnapshot
import com.pastafps.core.model.metrics.MemoryReading
import com.pastafps.core.model.metrics.Reading
import com.pastafps.core.model.metrics.ThermalLevel
import com.pastafps.core.model.metrics.UnavailableCause
import com.pastafps.core.model.metrics.BatteryReading
import com.pastafps.core.model.PerformanceMode
import com.pastafps.feature.gameturbo.R
import com.pastafps.feature.gameturbo.translator.ScreenTranslatorViewModel
import com.pastafps.feature.gameturbo.translator.TranslatorUiState
import com.pastafps.feature.gameturbo.turbo.GameTurboDependencies
import com.pastafps.feature.gameturbo.turbo.GameTurboViewModel
import java.text.DateFormat
import java.util.Date
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale

/**
 * Game Turbo: an in-app dashboard for one game.
 *
 * Three sections, kept separate on purpose:
 *  - Measured now: values read from Android on the last user refresh. Unavailable means not readable.
 *  - Saved for this game: the Room profile. Saving does not apply anything.
 *  - Applied to the device: always zero in this version.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameTurboScreen(
    packageName: String,
    dependencies: GameTurboDependencies,
    iconProvider: AppIconProvider,
    onBack: () -> Unit,
) {
    val turboVm: GameTurboViewModel = viewModel(
        key = "game-turbo-$packageName",
        factory = remember(packageName, dependencies) { GameTurboViewModel.factory(dependencies, packageName) },
    )
    val translatorVm: ScreenTranslatorViewModel = viewModel(
        key = "screen-translator-$packageName",
        factory = remember(dependencies) {
            ScreenTranslatorViewModel.factory(dependencies.capture, dependencies.cropper, dependencies.pipeline)
        },
    )
    val state by turboVm.uiState.collectAsStateWithLifecycle()
    val translatorState by translatorVm.uiState.collectAsStateWithLifecycle()

    // Captured frames must never outlive this screen.
    DisposableEffect(translatorVm) {
        onDispose { translatorVm.close() }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, turboVm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) turboVm.refreshAvailability()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        translatorVm.onConsentResult(result.resultCode, result.data)
    }

    val snackbar = remember { SnackbarHostState() }
    val launchText = state.launchOutcome?.let { outcomeText(it) }
    LaunchedEffect(state.launchToken) {
        if (launchText != null) snackbar.showSnackbar(launchText)
    }

    Scaffold(
        containerColor = PastaColors.Black,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.gt_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.gt_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PastaColors.Black,
                    titleContentColor = PastaColors.TextPrimary,
                    navigationIconContentColor = PastaColors.TextPrimary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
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
                game == null -> Text(stringResource(R.string.gt_not_in_library), color = PastaColors.TextSecondary)
                else -> {
                    GameHeader(game, iconProvider)
                    Spacer(Modifier.height(12.dp))
                    AvailabilityLine(state.availability)
                    Spacer(Modifier.height(8.dp))
                    state.sessionStartedAt?.let { startedAt ->
                        SessionNote(startedAt, onDismiss = turboVm::dismissSessionNote)
                        Spacer(Modifier.height(8.dp))
                    }
                    Button(
                        onClick = turboVm::launch,
                        enabled = state.canLaunch,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
                    ) {
                        Text(stringResource(if (state.busy) R.string.gt_launching else R.string.gt_launch))
                    }

                    Spacer(Modifier.height(20.dp))
                    SectionTitle(R.string.gt_section_measured)
                    MeasuredCard(
                        snapshot = state.snapshot,
                        sampling = state.sampling,
                        failed = state.metricsFailed,
                        onRefresh = turboVm::refreshMetrics,
                    )

                    Spacer(Modifier.height(20.dp))
                    SectionTitle(R.string.gt_section_saved)
                    SavedCard(game = game, report = state.report)

                    Spacer(Modifier.height(20.dp))
                    SectionTitle(R.string.gt_section_applied)
                    AppliedCard(report = state.report)

                    Spacer(Modifier.height(20.dp))
                    SectionTitle(R.string.tr_section_title)
                    TranslatorPanel(
                        state = translatorState,
                        onCapture = {
                            translatorVm.requestCapture()
                            try {
                                consentLauncher.launch(translatorVm.consentIntent())
                            } catch (e: ActivityNotFoundException) {
                                translatorVm.onConsentResult(Activity.RESULT_CANCELED, null)
                            }
                        },
                        onSelect = translatorVm::setSelection,
                        onClearSelection = translatorVm::clearSelection,
                        onSource = translatorVm::setSource,
                        onTarget = translatorVm::setTarget,
                        onTranslate = translatorVm::translate,
                        onClose = translatorVm::close,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(textRes: Int) {
    Text(
        stringResource(textRes),
        style = MaterialTheme.typography.titleMedium,
        color = PastaColors.TextPrimary,
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun GameHeader(game: LibraryGame, iconProvider: AppIconProvider) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppIcon(packageName = game.packageName, provider = iconProvider, modifier = Modifier.size(56.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(game.label, style = MaterialTheme.typography.titleLarge, color = PastaColors.TextPrimary)
            Text(game.packageName, style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
        }
    }
}

@Composable
private fun AvailabilityLine(status: AppAvailability?) {
    val text = status?.let { turboAvailabilityText(it) } ?: stringResource(R.string.gt_status_checking)
    val color = when (status) {
        AppAvailability.AVAILABLE -> PastaColors.Success
        null -> PastaColors.TextSecondary
        else -> PastaColors.Warning
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

@Composable
private fun SessionNote(startedAt: Long, onDismiss: () -> Unit) {
    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(startedAt))
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.CharcoalRaised),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(R.string.gt_session_note, time),
                style = MaterialTheme.typography.bodyMedium,
                color = PastaColors.TextPrimary,
            )
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.gt_session_dismiss)) }
        }
    }
}

@Composable
private fun MeasuredCard(
    snapshot: DeviceSnapshot?,
    sampling: Boolean,
    failed: Boolean,
    onRefresh: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val timeText = snapshot?.let {
                stringResource(
                    R.string.gt_sampled_at,
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it.takenAtMillis)),
                )
            } ?: stringResource(R.string.gt_never_sampled)
            Text(timeText, style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
            if (failed) {
                Text(stringResource(R.string.gt_sample_failed), color = PastaColors.Warning, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))

            if (snapshot != null) {
                val context = LocalContext.current
                MetricRow(
                    title = stringResource(R.string.gt_metric_memory),
                    reading = snapshot.memory,
                ) { memory: MemoryReading ->
                    val used = Formatter.formatShortFileSize(context, memory.usedBytes)
                    val total = Formatter.formatShortFileSize(context, memory.totalBytes)
                    val base = stringResource(R.string.gt_metric_memory_value, used, total)
                    if (memory.lowMemory) "$base · ${stringResource(R.string.gt_low_memory)}" else base
                }
                MetricRow(stringResource(R.string.gt_metric_battery), snapshot.battery) { battery: BatteryReading ->
                    val charging = if (battery.charging) stringResource(R.string.gt_charging) else stringResource(R.string.gt_not_charging)
                    "${battery.levelPercent}% · $charging"
                }
                MetricRow(stringResource(R.string.gt_metric_battery_temp), snapshot.battery) { battery: BatteryReading ->
                    battery.temperatureCelsius?.let { stringResource(R.string.gt_temp_value, it) }
                        ?: stringResource(R.string.gt_unavailable)
                }
                MetricRow(stringResource(R.string.gt_metric_thermal), snapshot.thermal) { level: ThermalLevel ->
                    stringResource(thermalLabel(level))
                }
                MetricRow(stringResource(R.string.gt_metric_refresh), snapshot.displayRefreshHz) { hz: Float ->
                    stringResource(R.string.gt_refresh_value, hz)
                }
                MetricRow(stringResource(R.string.gt_metric_cpu), snapshot.cpuUsagePercent) { v: Float ->
                    stringResource(R.string.gt_percent_value, v)
                }
                MetricRow(stringResource(R.string.gt_metric_gpu), snapshot.gpuUsagePercent) { v: Float ->
                    stringResource(R.string.gt_percent_value, v)
                }
                MetricRow(stringResource(R.string.gt_metric_fps), snapshot.framesPerSecond) { v: Float ->
                    stringResource(R.string.gt_fps_value, v)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.gt_device_info, snapshot.device.manufacturer, snapshot.device.model, snapshot.device.androidRelease),
                    style = MaterialTheme.typography.bodySmall,
                    color = PastaColors.TextSecondary,
                )
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onRefresh, enabled = !sampling, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (sampling) R.string.gt_measuring else R.string.gt_refresh))
            }
        }
    }
}

/**
 * One metric. A Measured value is shown as text; an Unavailable one shows the word "Unavailable"
 * and the reason. Nothing is ever estimated to fill the gap.
 */
@Composable
private fun <T> MetricRow(
    title: String,
    reading: Reading<T>,
    format: @Composable (T) -> String,
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = PastaColors.TextSecondary)
        when (reading) {
            is Reading.Measured -> Text(format(reading.value), style = MaterialTheme.typography.bodyLarge, color = PastaColors.TextPrimary)
            is Reading.Unavailable -> {
                Text(stringResource(R.string.gt_unavailable), style = MaterialTheme.typography.bodyLarge, color = PastaColors.Warning)
                Text(stringResource(unavailableReason(reading.cause)), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun SavedCard(game: LibraryGame, report: FocusReport?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val mode = game.profile.performanceMode
            Text(
                stringResource(R.string.gt_saved_mode, stringResource(modeLabel(mode))),
                color = PastaColors.TextPrimary,
            )
            val category = game.categoryName ?: stringResource(R.string.gt_no_category)
            Text(stringResource(R.string.gt_saved_category, category), color = PastaColors.TextPrimary)
            val notes = game.profile.notes.ifBlank { stringResource(R.string.gt_no_notes) }
            Text(stringResource(R.string.gt_saved_notes, notes), color = PastaColors.TextPrimary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.gt_saved_only_note),
                style = MaterialTheme.typography.bodySmall,
                color = PastaColors.Warning,
            )
        }
    }
}

@Composable
private fun AppliedCard(report: FocusReport?) {
    val applied = report?.deviceSettingsApplied ?: 0
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(R.string.gt_applied_count, applied),
                style = MaterialTheme.typography.titleMedium,
                color = PastaColors.TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.gt_applied_explain),
                style = MaterialTheme.typography.bodySmall,
                color = PastaColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun TranslatorPanel(
    state: TranslatorUiState,
    onCapture: () -> Unit,
    onSelect: (com.pastafps.core.model.translator.PixelRect?) -> Unit,
    onClearSelection: () -> Unit,
    onSource: (String?) -> Unit,
    onTarget: (String) -> Unit,
    onTranslate: () -> Unit,
    onClose: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(R.string.tr_intro),
                style = MaterialTheme.typography.bodySmall,
                color = PastaColors.TextSecondary,
            )
            state.captureFailure?.let { failure ->
                Spacer(Modifier.height(8.dp))
                Text(stringResource(captureFailureText(failure)), color = PastaColors.Warning, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(10.dp))

            val canCapture = state.phase == com.pastafps.feature.gameturbo.translator.TranslatorPhase.IDLE ||
                state.phase == com.pastafps.feature.gameturbo.translator.TranslatorPhase.SELECTING ||
                state.phase == com.pastafps.feature.gameturbo.translator.TranslatorPhase.RESULT
            Button(
                onClick = onCapture,
                enabled = canCapture,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
            ) { Text(stringResource(R.string.tr_capture)) }

            val frame = state.frame
            if (frame != null) {
                Spacer(Modifier.height(10.dp))
                FrameSelector(
                    bitmap = frame.bitmap,
                    selection = state.selection,
                    enabled = state.phase != com.pastafps.feature.gameturbo.translator.TranslatorPhase.TRANSLATING,
                    onSelect = onSelect,
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.tr_hint_select), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)

                Spacer(Modifier.height(10.dp))
                LanguageChoices(state = state, onSource = onSource, onTarget = onTarget)

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onTranslate,
                        enabled = state.phase == com.pastafps.feature.gameturbo.translator.TranslatorPhase.SELECTING,
                        colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
                    ) { Text(stringResource(R.string.tr_translate)) }
                    OutlinedButton(onClick = onClearSelection, enabled = state.selection != null) {
                        Text(stringResource(R.string.tr_clear_selection))
                    }
                    TextButton(onClick = onClose) { Text(stringResource(R.string.tr_close)) }
                }

                if (state.phase == com.pastafps.feature.gameturbo.translator.TranslatorPhase.TRANSLATING) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = PastaColors.Red, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.tr_translating), color = PastaColors.TextSecondary)
                    }
                }

                if (state.phase == com.pastafps.feature.gameturbo.translator.TranslatorPhase.RESULT) {
                    Spacer(Modifier.height(10.dp))
                    ResultBlock(state = state, onRetry = onTranslate)
                }
            }
        }
    }
}

@Composable
private fun LanguageChoices(
    state: TranslatorUiState,
    onSource: (String?) -> Unit,
    onTarget: (String) -> Unit,
) {
    Text(stringResource(R.string.tr_source), style = MaterialTheme.typography.labelLarge, color = PastaColors.TextSecondary)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = state.sourceTag == null,
            onClick = { onSource(null) },
            label = { Text(stringResource(R.string.tr_source_auto)) },
        )
        listOf("en", "zh", "ja", "ko").forEach { tag ->
            FilterChip(
                selected = state.sourceTag == tag,
                onClick = { onSource(tag) },
                label = { Text(stringResource(sourceLabel(tag))) },
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(stringResource(R.string.tr_target), style = MaterialTheme.typography.labelLarge, color = PastaColors.TextSecondary)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ar", "en").forEach { tag ->
            FilterChip(
                selected = state.targetTag == tag,
                onClick = { onTarget(tag) },
                label = { Text(stringResource(if (tag == "ar") R.string.tr_lang_ar else R.string.tr_lang_en)) },
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    Text(stringResource(R.string.tr_arabic_source_note), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
}

@Composable
private fun ResultBlock(state: TranslatorUiState, onRetry: () -> Unit) {
    val context = LocalContext.current
    var copied by remember(state.outcome) { mutableStateOf(false) }
    when (val outcome = state.outcome) {
        is com.pastafps.core.model.translator.TranslationOutcome.Translated -> {
            Text(stringResource(R.string.tr_original), style = MaterialTheme.typography.labelLarge, color = PastaColors.TextSecondary)
            Text(outcome.originalText, color = PastaColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.tr_translated), style = MaterialTheme.typography.labelLarge, color = PastaColors.TextSecondary)
            Text(outcome.translatedText, style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = {
                    copyToClipboard(context, outcome.translatedText)
                    copied = true
                }) {
                    Text(stringResource(if (copied) R.string.tr_copied else R.string.tr_copy))
                }
                TextButton(onClick = onRetry) { Text(stringResource(R.string.tr_retry)) }
            }
        }
        is com.pastafps.core.model.translator.TranslationOutcome.Failed -> {
            Text(stringResource(translatorFailureText(outcome.reason)), color = PastaColors.Warning, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.tr_retry)) }
        }
        null -> Unit
    }
}

/** Drag to select a region of the held frame. The selection is converted to frame pixels. */
@Composable
private fun FrameSelector(
    bitmap: android.graphics.Bitmap,
    selection: com.pastafps.core.model.translator.PixelRect?,
    enabled: Boolean,
    onSelect: (com.pastafps.core.model.translator.PixelRect?) -> Unit,
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .background(PastaColors.Black)
            .pointerInput(bitmap, enabled) {
                if (enabled) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragStart = offset
                            dragEnd = offset
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            dragEnd = change.position
                        },
                        onDragEnd = {
                            val a = dragStart
                            val b = dragEnd
                            dragStart = null
                            dragEnd = null
                            if (a != null && b != null) {
                                onSelect(
                                    dragToFrameRect(
                                        start = a.x to a.y,
                                        end = b.x to b.y,
                                        boxWidth = size.width.toFloat(),
                                        boxHeight = size.height.toFloat(),
                                        imageWidth = bitmap.width,
                                        imageHeight = bitmap.height,
                                    ),
                                )
                            }
                        },
                        onDragCancel = {
                            dragStart = null
                            dragEnd = null
                        },
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val layout = fitLayout(size.width, size.height, bitmap.width, bitmap.height)
            selection?.let { r ->
                drawRect(
                    color = PastaColors.Red,
                    topLeft = Offset(layout.toDisplayX(r.left), layout.toDisplayY(r.top)),
                    size = Size(r.width * layout.scale, r.height * layout.scale),
                    style = Stroke(width = 4f),
                )
            }
            val a = dragStart
            val b = dragEnd
            if (a != null && b != null) {
                drawRect(
                    color = PastaColors.Orange,
                    topLeft = Offset(minOf(a.x, b.x), minOf(a.y, b.y)),
                    size = Size(kotlin.math.abs(a.x - b.x), kotlin.math.abs(a.y - b.y)),
                    style = Stroke(width = 3f),
                )
            }
        }
    }
}

private fun copyToClipboard(context: android.content.Context, text: String) {
    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("PASTA FPS translation", text))
}

@Composable
private fun outcomeText(outcome: LaunchOutcome): String = when (outcome) {
    is LaunchOutcome.Started -> stringResource(
        if (outcome.historyRecorded) R.string.gt_msg_launched else R.string.gt_msg_history_not_saved,
    )
    is LaunchOutcome.Unavailable -> turboAvailabilityText(outcome.status)
    is LaunchOutcome.Failed -> stringResource(
        if (outcome.code == FailureCodes.NOT_VISIBLE) R.string.gt_msg_not_visible else R.string.gt_msg_launch_failed,
    )
}

@Composable
private fun turboAvailabilityText(status: AppAvailability): String = stringResource(
    when (status) {
        AppAvailability.AVAILABLE -> R.string.gt_status_available
        AppAvailability.NOT_INSTALLED -> R.string.gt_status_not_installed
        AppAvailability.DISABLED -> R.string.gt_status_disabled
        AppAvailability.NOT_LAUNCHABLE -> R.string.gt_status_not_launchable
    },
)

private fun unavailableReason(cause: UnavailableCause): Int = when (cause) {
    UnavailableCause.NO_PUBLIC_API -> R.string.gt_reason_no_public_api
    UnavailableCause.REQUIRES_NEWER_ANDROID -> R.string.gt_reason_newer_android
    UnavailableCause.NOT_READABLE -> R.string.gt_reason_not_readable
}

private fun thermalLabel(level: ThermalLevel): Int = when (level) {
    ThermalLevel.NONE -> R.string.gt_thermal_none
    ThermalLevel.LIGHT -> R.string.gt_thermal_light
    ThermalLevel.MODERATE -> R.string.gt_thermal_moderate
    ThermalLevel.SEVERE -> R.string.gt_thermal_severe
    ThermalLevel.CRITICAL -> R.string.gt_thermal_critical
    ThermalLevel.EMERGENCY -> R.string.gt_thermal_emergency
    ThermalLevel.SHUTDOWN -> R.string.gt_thermal_shutdown
}

private fun modeLabel(mode: PerformanceMode): Int = when (mode) {
    PerformanceMode.BALANCED -> R.string.gt_mode_balanced
    PerformanceMode.PERFORMANCE -> R.string.gt_mode_performance
    PerformanceMode.BATTERY_SAVER -> R.string.gt_mode_battery
    PerformanceMode.THERMAL_PROTECTION -> R.string.gt_mode_thermal
    PerformanceMode.CUSTOM -> R.string.gt_mode_custom
}

private fun sourceLabel(tag: String): Int = when (tag) {
    "en" -> R.string.tr_lang_en
    "zh" -> R.string.tr_lang_zh
    "ja" -> R.string.tr_lang_ja
    else -> R.string.tr_lang_ko
}

private fun captureFailureText(failure: com.pastafps.core.model.capture.CaptureFailure): Int = when (failure) {
    com.pastafps.core.model.capture.CaptureFailure.CONSENT_DENIED -> R.string.tr_fail_consent_denied
    com.pastafps.core.model.capture.CaptureFailure.CONSENT_MISSING -> R.string.tr_fail_consent_missing
    com.pastafps.core.model.capture.CaptureFailure.TIMEOUT -> R.string.tr_fail_timeout
    com.pastafps.core.model.capture.CaptureFailure.PROJECTION_UNAVAILABLE -> R.string.tr_fail_projection
    com.pastafps.core.model.capture.CaptureFailure.BLANK_FRAME -> R.string.tr_fail_blank
    com.pastafps.core.model.capture.CaptureFailure.SERVICE_ERROR -> R.string.tr_fail_service
}

private fun translatorFailureText(failure: com.pastafps.core.model.translator.TranslatorFailure): Int = when (failure) {
    com.pastafps.core.model.translator.TranslatorFailure.NO_TEXT_FOUND -> R.string.tr_fail_no_text
    com.pastafps.core.model.translator.TranslatorFailure.LANGUAGE_UNDETERMINED -> R.string.tr_fail_undetermined
    com.pastafps.core.model.translator.TranslatorFailure.SAME_LANGUAGE -> R.string.tr_fail_same
    com.pastafps.core.model.translator.TranslatorFailure.UNSUPPORTED_SOURCE -> R.string.tr_fail_unsupported_source
    com.pastafps.core.model.translator.TranslatorFailure.UNSUPPORTED_TARGET -> R.string.tr_fail_unsupported_target
    com.pastafps.core.model.translator.TranslatorFailure.OCR_FAILED -> R.string.tr_fail_ocr
    com.pastafps.core.model.translator.TranslatorFailure.DETECTION_FAILED -> R.string.tr_fail_detection
    com.pastafps.core.model.translator.TranslatorFailure.MODEL_UNAVAILABLE -> R.string.tr_fail_model
    com.pastafps.core.model.translator.TranslatorFailure.TRANSLATION_FAILED -> R.string.tr_fail_translation
}

@Composable
private fun AppIcon(packageName: String, provider: AppIconProvider, modifier: Modifier) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = packageName) {
        value = provider.icon(packageName)?.asImageBitmap()
    }
    Box(
        modifier = modifier.background(PastaColors.CharcoalRaised),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(bitmap = loaded, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}
