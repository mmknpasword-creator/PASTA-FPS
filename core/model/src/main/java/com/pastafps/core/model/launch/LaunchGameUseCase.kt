package com.pastafps.core.model.launch

import com.pastafps.core.common.AppResult
import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.GameLauncher
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.code

/**
 * Launch sequence:
 *  1. Check availability. Stop without launching if the app is not usable.
 *  2. Ask Android to start it through the launcher intent. Stop on failure.
 *  3. Track the session and record launch history.
 *
 * History is written only after a successful start, so a failed launch never appears in history.
 * If history cannot be written, the game still started and the outcome says so.
 */
class LaunchGameUseCase(
    private val availability: AppAvailabilityChecker,
    private val launcher: GameLauncher,
    private val library: GameLibraryRepository,
    private val sessions: GameSessionTracker,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun launch(game: LibraryGame): LaunchOutcome {
        val status = availability.check(game.packageName)
        if (status != AppAvailability.AVAILABLE) {
            return LaunchOutcome.Unavailable(status)
        }

        return when (val started = launcher.launch(game.packageName)) {
            is AppResult.Failure -> LaunchOutcome.Failed(started.code() ?: FailureCodes.LAUNCH_FAILED)
            is AppResult.Success -> {
                val now = clock()
                val session = GameSession(game.packageName, game.label, now)
                sessions.start(session)
                val recorded = library.recordLaunch(game.packageName, now) is AppResult.Success
                LaunchOutcome.Started(session, historyRecorded = recorded)
            }
        }
    }
}
