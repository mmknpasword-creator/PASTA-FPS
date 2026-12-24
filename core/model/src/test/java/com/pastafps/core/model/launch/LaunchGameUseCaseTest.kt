package com.pastafps.core.model.launch

import com.pastafps.core.common.AppResult
import com.pastafps.core.common.UnavailableReason
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.FakeAvailabilityChecker
import com.pastafps.core.model.FakeGameLauncher
import com.pastafps.core.model.FakeGameLibrary
import com.pastafps.core.model.sampleGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchGameUseCaseTest {

    private fun useCase(
        availability: FakeAvailabilityChecker,
        launcher: FakeGameLauncher,
        library: FakeGameLibrary,
        tracker: GameSessionTracker,
        now: Long = 1_000L,
    ) = LaunchGameUseCase(availability, launcher, library, tracker, clock = { now })

    @Test
    fun available_app_is_launched_tracked_and_recorded_in_history() {
        val launcher = FakeGameLauncher()
        val library = FakeGameLibrary()
        val tracker = InMemoryGameSessionTracker()

        val outcome = kotlinx.coroutines.runBlocking {
            useCase(FakeAvailabilityChecker(AppAvailability.AVAILABLE), launcher, library, tracker, now = 42L)
                .launch(sampleGame("com.example.game", "Example"))
        }

        assertTrue(outcome is LaunchOutcome.Started)
        val started = outcome as LaunchOutcome.Started
        assertTrue(started.historyRecorded)
        assertEquals(1, launcher.calls)
        assertEquals(listOf("com.example.game" to 42L), library.launches)
        assertEquals(GameSession("com.example.game", "Example", 42L), tracker.activeSession.value)
    }

    @Test
    fun not_installed_app_is_never_launched_and_leaves_no_history() {
        val launcher = FakeGameLauncher()
        val library = FakeGameLibrary()
        val tracker = InMemoryGameSessionTracker()

        val outcome = kotlinx.coroutines.runBlocking {
            useCase(FakeAvailabilityChecker(AppAvailability.NOT_INSTALLED), launcher, library, tracker)
                .launch(sampleGame())
        }

        assertEquals(LaunchOutcome.Unavailable(AppAvailability.NOT_INSTALLED), outcome)
        assertEquals(0, launcher.calls)
        assertTrue(library.launches.isEmpty())
        assertNull(tracker.activeSession.value)
    }

    @Test
    fun disabled_app_reports_disabled_without_launching() {
        val launcher = FakeGameLauncher()
        val outcome = kotlinx.coroutines.runBlocking {
            useCase(FakeAvailabilityChecker(AppAvailability.DISABLED), launcher, FakeGameLibrary(), InMemoryGameSessionTracker())
                .launch(sampleGame())
        }
        assertEquals(LaunchOutcome.Unavailable(AppAvailability.DISABLED), outcome)
        assertEquals(0, launcher.calls)
    }

    @Test
    fun launcher_failure_is_reported_and_history_is_not_written() {
        val launcher = FakeGameLauncher(
            AppResult.Failure(UnavailableReason.NotAvailable(FailureCodes.NOT_VISIBLE)),
        )
        val library = FakeGameLibrary()
        val tracker = InMemoryGameSessionTracker()

        val outcome = kotlinx.coroutines.runBlocking {
            useCase(FakeAvailabilityChecker(), launcher, library, tracker).launch(sampleGame())
        }

        assertEquals(LaunchOutcome.Failed(FailureCodes.NOT_VISIBLE), outcome)
        assertTrue(library.launches.isEmpty())
        assertNull(tracker.activeSession.value)
    }

    @Test
    fun launcher_failure_without_code_defaults_to_launch_failed() {
        val launcher = FakeGameLauncher(AppResult.Failure(UnavailableReason.NeedsRoot("op")))
        val outcome = kotlinx.coroutines.runBlocking {
            useCase(FakeAvailabilityChecker(), launcher, FakeGameLibrary(), InMemoryGameSessionTracker()).launch(sampleGame())
        }
        assertEquals(LaunchOutcome.Failed(FailureCodes.LAUNCH_FAILED), outcome)
    }

    @Test
    fun history_write_failure_still_reports_started_and_keeps_session() {
        val library = FakeGameLibrary().apply {
            recordLaunchResult = AppResult.Failure(UnavailableReason.NotAvailable(FailureCodes.DATABASE))
        }
        val tracker = InMemoryGameSessionTracker()

        val outcome = kotlinx.coroutines.runBlocking {
            useCase(FakeAvailabilityChecker(), FakeGameLauncher(), library, tracker).launch(sampleGame())
        }

        assertTrue(outcome is LaunchOutcome.Started)
        assertEquals(false, (outcome as LaunchOutcome.Started).historyRecorded)
        assertTrue(tracker.activeSession.value != null)
    }
}
