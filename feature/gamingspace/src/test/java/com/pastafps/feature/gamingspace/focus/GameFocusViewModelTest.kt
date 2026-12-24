package com.pastafps.feature.gamingspace.focus

import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.PerformanceMode
import com.pastafps.core.model.focus.SettingKey
import com.pastafps.core.model.focus.SettingScope
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.launch.InMemoryGameSessionTracker
import com.pastafps.core.model.launch.LaunchGameUseCase
import com.pastafps.core.common.AppResult
import com.pastafps.core.common.UnavailableReason
import com.pastafps.core.model.FailureCodes
import com.pastafps.feature.gamingspace.FakeAvailability
import com.pastafps.feature.gamingspace.FakeCategories
import com.pastafps.feature.gamingspace.FakeGameLibrary
import com.pastafps.feature.gamingspace.FakeLauncher
import com.pastafps.feature.gamingspace.focusGame
import com.pastafps.feature.gamingspace.state.MessageKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** NOT RUN: no compiler or test runner is available in this environment. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameFocusViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        library: FakeGameLibrary,
        availability: FakeAvailability,
        launcher: FakeLauncher,
        tracker: InMemoryGameSessionTracker = InMemoryGameSessionTracker(),
    ): GameFocusViewModel = GameFocusViewModel(
        packageName = "com.example.game",
        library = library,
        categories = FakeCategories(),
        availabilityChecker = availability,
        launchUseCase = LaunchGameUseCase(availability, launcher, library, tracker, clock = { 500L }),
        tracker = tracker,
    )

    @Test
    fun loads_saved_profile_and_reports_no_device_setting_applied() = runTest(dispatcher) {
        val library = FakeGameLibrary(listOf(focusGame(GameProfile(performanceMode = PerformanceMode.PERFORMANCE))))
        val vm = viewModel(library, FakeAvailability(AppAvailability.AVAILABLE), FakeLauncher())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.loaded)
        assertEquals("Example", state.game?.label)
        assertEquals(PerformanceMode.PERFORMANCE, state.game?.profile?.performanceMode)
        assertEquals(0, state.report?.deviceSettingsApplied)
        val modeSetting = state.report!!.settings.single { it.key == SettingKey.PERFORMANCE_MODE }
        assertEquals(SettingScope.DEVICE, modeSetting.scope)
        assertFalse(modeSetting.applied)
        assertTrue(state.canLaunch)
    }

    @Test
    fun game_missing_from_library_is_loaded_but_cannot_launch() = runTest(dispatcher) {
        val vm = viewModel(FakeGameLibrary(), FakeAvailability(AppAvailability.AVAILABLE), FakeLauncher())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.loaded)
        assertNull(state.game)
        assertNull(state.report)
        assertFalse(state.canLaunch)
    }

    @Test
    fun unavailable_app_shows_its_status_and_launch_never_reaches_the_platform() = runTest(dispatcher) {
        val launcher = FakeLauncher()
        val library = FakeGameLibrary(listOf(focusGame()))
        val vm = viewModel(library, FakeAvailability(AppAvailability.NOT_INSTALLED), launcher)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(AppAvailability.NOT_INSTALLED, vm.uiState.value.availability)
        assertFalse(vm.uiState.value.canLaunch)

        vm.launch()
        advanceUntilIdle()

        assertEquals(0, launcher.calls)
        assertTrue(library.launches.isEmpty())
        val message = vm.uiState.value.message
        assertNotNull(message)
        assertEquals(MessageKind.LAUNCH_UNAVAILABLE, message!!.kind)
        assertEquals(AppAvailability.NOT_INSTALLED, message.availability)
    }

    @Test
    fun successful_launch_is_recorded_and_tracked_as_a_session() = runTest(dispatcher) {
        val launcher = FakeLauncher()
        val library = FakeGameLibrary(listOf(focusGame()))
        val tracker = InMemoryGameSessionTracker()
        val vm = viewModel(library, FakeAvailability(AppAvailability.AVAILABLE), launcher, tracker)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.launch()
        advanceUntilIdle()

        assertEquals(1, launcher.calls)
        assertEquals(listOf("com.example.game" to 500L), library.launches)
        assertEquals(MessageKind.LAUNCHED, vm.uiState.value.message?.kind)
        assertEquals(500L, vm.uiState.value.sessionStartedAt)
    }

    @Test
    fun platform_launch_failure_is_reported_and_writes_no_history() = runTest(dispatcher) {
        val launcher = FakeLauncher(AppResult.Failure(UnavailableReason.NotAvailable(FailureCodes.NOT_VISIBLE)))
        val library = FakeGameLibrary(listOf(focusGame()))
        val vm = viewModel(library, FakeAvailability(AppAvailability.AVAILABLE), launcher)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.launch()
        advanceUntilIdle()

        assertEquals(1, launcher.calls)
        assertTrue(library.launches.isEmpty())
        assertEquals(MessageKind.LAUNCH_NOT_VISIBLE, vm.uiState.value.message?.kind)
        assertNull(vm.uiState.value.sessionStartedAt)
    }

    @Test
    fun saving_a_profile_goes_through_the_repository() = runTest(dispatcher) {
        val library = FakeGameLibrary(listOf(focusGame()))
        val vm = viewModel(library, FakeAvailability(AppAvailability.AVAILABLE), FakeLauncher())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.saveProfile(GameProfile(performanceMode = PerformanceMode.BATTERY_SAVER, notes = "n"))
        advanceUntilIdle()

        assertEquals(1, library.profileUpdates.size)
        assertEquals(PerformanceMode.BATTERY_SAVER, library.profileUpdates.single().second.performanceMode)
        assertEquals(MessageKind.SAVED, vm.uiState.value.message?.kind)
    }
}
