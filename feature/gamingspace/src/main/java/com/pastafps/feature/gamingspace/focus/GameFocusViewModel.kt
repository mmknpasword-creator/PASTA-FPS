package com.pastafps.feature.gamingspace.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pastafps.core.common.AppResult
import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.CategoryRepository
import com.pastafps.core.model.GameCategory
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.focus.FocusReport
import com.pastafps.core.model.focus.buildFocusReport
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.launch.GameSessionTracker
import com.pastafps.core.model.launch.LaunchGameUseCase
import com.pastafps.core.model.launch.LaunchOutcome
import com.pastafps.feature.gamingspace.state.MessageKind
import com.pastafps.feature.gamingspace.state.UiMessage
import com.pastafps.feature.gamingspace.state.launchMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything Game Focus needs from the app. Built once in the app module. */
class GameFocusDependencies(
    val library: GameLibraryRepository,
    val categories: CategoryRepository,
    val availability: AppAvailabilityChecker,
    val launchUseCase: LaunchGameUseCase,
    val tracker: GameSessionTracker,
)

data class GameFocusUiState(
    /** False until the first repository emission. */
    val loaded: Boolean = false,
    val game: LibraryGame? = null,
    val report: FocusReport? = null,
    val categories: List<GameCategory> = emptyList(),
    val availability: AppAvailability? = null,
    val busy: Boolean = false,
    val canLaunch: Boolean = false,
    /** Non-null when the game was launched and the session is still tracked in memory. */
    val sessionStartedAt: Long? = null,
    val message: UiMessage? = null,
)

private data class FocusControls(
    val availability: AppAvailability? = null,
    val busy: Boolean = false,
    val message: UiMessage? = null,
    val sessionDismissed: Boolean = false,
)

/**
 * Game Focus for one library game. Loads the saved profile from Room, reports which settings are
 * in effect, checks whether the app can be started, and launches it through the shared use case.
 *
 * Reads [uiState].value when launching, so the screen must keep the state collected.
 */
class GameFocusViewModel(
    private val packageName: String,
    private val library: GameLibraryRepository,
    private val categories: CategoryRepository,
    private val availabilityChecker: AppAvailabilityChecker,
    private val launchUseCase: LaunchGameUseCase,
    private val tracker: GameSessionTracker,
) : ViewModel() {

    private val controls = MutableStateFlow(FocusControls())

    val uiState: StateFlow<GameFocusUiState> = combine(
        library.observeGame(packageName),
        categories.observeCategories(),
        controls,
        tracker.activeSession,
    ) { game, cats, c, session ->
        GameFocusUiState(
            loaded = true,
            game = game,
            report = game?.let { buildFocusReport(it.profile, it.categoryName) },
            categories = cats,
            availability = c.availability,
            busy = c.busy,
            canLaunch = game != null && c.availability == AppAvailability.AVAILABLE && !c.busy,
            sessionStartedAt = session
                ?.takeIf { it.packageName == packageName && !c.sessionDismissed }
                ?.startedAtMillis,
            message = c.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameFocusUiState())

    init {
        refreshAvailability()
    }

    /** Re-checks whether the app can start. Called on init and whenever the screen resumes. */
    fun refreshAvailability() {
        viewModelScope.launch {
            val status = availabilityChecker.check(packageName)
            controls.update { it.copy(availability = status) }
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
                    message = launchMessage(outcome, System.nanoTime()),
                )
            }
        }
    }

    /** Hides the "launched" note in this screen. Does not stop or change any game. */
    fun dismissSessionNote() = controls.update { it.copy(sessionDismissed = true) }

    fun saveProfile(profile: GameProfile) = viewModelScope.launch {
        val result = library.updateProfile(packageName, profile)
        val kind = if (result is AppResult.Success) MessageKind.SAVED else MessageKind.ERROR
        controls.update { it.copy(message = UiMessage(kind, System.nanoTime())) }
    }

    companion object {
        fun factory(deps: GameFocusDependencies, packageName: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = GameFocusViewModel(
                    packageName = packageName,
                    library = deps.library,
                    categories = deps.categories,
                    availabilityChecker = deps.availability,
                    launchUseCase = deps.launchUseCase,
                    tracker = deps.tracker,
                ) as T
            }
    }
}
