package com.pastafps.feature.gameturbo.turbo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.focus.FocusReport
import com.pastafps.core.model.focus.buildFocusReport
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.launch.GameSessionTracker
import com.pastafps.core.model.launch.LaunchGameUseCase
import com.pastafps.core.model.launch.LaunchOutcome
import com.pastafps.core.model.metrics.DeviceMetricsSource
import com.pastafps.core.model.metrics.DeviceSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Game Turbo dashboard for one game.
 *
 * Measurements are taken only when the screen opens or the user presses Refresh. Nothing polls.
 * Saved settings come from the Room profile. Applied settings come from [FocusReport], which
 * currently reports zero device settings applied.
 */
data class GameTurboUiState(
    val loaded: Boolean = false,
    val game: LibraryGame? = null,
    val report: FocusReport? = null,
    val availability: AppAvailability? = null,
    val snapshot: DeviceSnapshot? = null,
    val sampling: Boolean = false,
    val metricsFailed: Boolean = false,
    val busy: Boolean = false,
    val canLaunch: Boolean = false,
    val sessionStartedAt: Long? = null,
    val launchOutcome: LaunchOutcome? = null,
    val launchToken: Long = 0L,
)

private data class TurboControls(
    val availability: AppAvailability? = null,
    val snapshot: DeviceSnapshot? = null,
    val sampling: Boolean = false,
    val metricsFailed: Boolean = false,
    val busy: Boolean = false,
    val launchOutcome: LaunchOutcome? = null,
    val launchToken: Long = 0L,
    val sessionDismissed: Boolean = false,
)

class GameTurboViewModel(
    private val packageName: String,
    private val library: GameLibraryRepository,
    private val metrics: DeviceMetricsSource,
    private val availabilityChecker: AppAvailabilityChecker,
    private val launchUseCase: LaunchGameUseCase,
    private val tracker: GameSessionTracker,
) : ViewModel() {

    private val controls = MutableStateFlow(TurboControls())

    val uiState: StateFlow<GameTurboUiState> = combine(
        library.observeGame(packageName),
        controls,
        tracker.activeSession,
    ) { game, c, session ->
        GameTurboUiState(
            loaded = true,
            game = game,
            report = game?.let { buildFocusReport(it.profile, it.categoryName) },
            availability = c.availability,
            snapshot = c.snapshot,
            sampling = c.sampling,
            metricsFailed = c.metricsFailed,
            busy = c.busy,
            canLaunch = game != null && c.availability == AppAvailability.AVAILABLE && !c.busy,
            sessionStartedAt = session
                ?.takeIf { it.packageName == packageName && !c.sessionDismissed }
                ?.startedAtMillis,
            launchOutcome = c.launchOutcome,
            launchToken = c.launchToken,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameTurboUiState())

    init {
        refreshAvailability()
        refreshMetrics()
    }

    fun refreshAvailability() {
        viewModelScope.launch {
            val status = availabilityChecker.check(packageName)
            controls.update { it.copy(availability = status) }
        }
    }

    /** Takes one on-demand sample. Failures keep the last good sample and show a notice. */
    fun refreshMetrics() {
        viewModelScope.launch {
            controls.update { it.copy(sampling = true) }
            try {
                val snapshot = metrics.sample()
                controls.update { it.copy(snapshot = snapshot, sampling = false, metricsFailed = false) }
            } catch (e: Exception) {
                controls.update { it.copy(sampling = false, metricsFailed = true) }
            }
        }
    }

    fun launch() {
        val game = uiState.value.game ?: return
        if (controls.value.busy) return
        viewModelScope.launch {
            controls.update { it.copy(busy = true, sessionDismissed = false) }
            val outcome = launchUseCase.launch(game)
            controls.update { c ->
                c.copy(
                    busy = false,
                    availability = (outcome as? LaunchOutcome.Unavailable)?.status ?: c.availability,
                    launchOutcome = outcome,
                    launchToken = c.launchToken + 1,
                )
            }
        }
    }

    fun dismissSessionNote() = controls.update { it.copy(sessionDismissed = true) }

    companion object {
        fun factory(deps: GameTurboDependencies, packageName: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = GameTurboViewModel(
                    packageName = packageName,
                    library = deps.library,
                    metrics = deps.metrics,
                    availabilityChecker = deps.availability,
                    launchUseCase = deps.launchUseCase,
                    tracker = deps.tracker,
                ) as T
            }
    }
}
