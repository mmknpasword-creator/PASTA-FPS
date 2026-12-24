package com.pastafps.feature.gameturbo.turbo

import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.PerformanceMode
import com.pastafps.core.model.focus.SettingKey
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.launch.InMemoryGameSessionTracker
import com.pastafps.core.model.launch.LaunchGameUseCase
import com.pastafps.core.model.launch.LaunchOutcome
import com.pastafps.core.model.metrics.Reading
import com.pastafps.core.model.metrics.UnavailableCause
import com.pastafps.feature.gameturbo.FakeAvailability
import com.pastafps.feature.gameturbo.FakeLauncher
import com.pastafps.feature.gameturbo.FakeLibrary
import com.pastafps.feature.gameturbo.FakeMetrics
import com.pastafps.feature.gameturbo.snapshot
import com.pastafps.feature.gameturbo.turboGame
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** NOT RUN: no compiler or test runner is available. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameTurboViewModelTest {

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
        library: FakeLibrary,
        metrics: FakeMetrics,
        availability: FakeAvailability,
        launcher: FakeLauncher,
    ): GameTurboViewModel {
        val tracker = InMemoryGameSessionTracker()
        return GameTurboViewModel(
            packageName = "com.example.game",
            library = library,
            metrics = metrics,
            availabilityChecker = availability,
            launchUseCase = LaunchGameUseCase(availability, launcher, library, tracker, clock = { 900L }),
            tracker = tracker,
        )
    }

    @Test
    fun dashboard_loads_saved_profile_and_the_measured_snapshot() = runTest(dispatcher) {
        val library = FakeLibrary(listOf(turboGame(GameProfile(performanceMode = PerformanceMode.PERFORMANCE))))
        val vm = viewModel(library, FakeMetrics(snapshot()), FakeAvailability(AppAvailability.AVAILABLE), FakeLauncher())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.loaded)
        assertEquals("Example", state.game?.label)
        assertNotNull(state.snapshot)
        assertTrue(state.snapshot!!.memory is Reading.Measured)
        assertEquals(PerformanceMode.PERFORMANCE, state.game?.profile?.performanceMode)
    }

    @Test
    fun saved_mode_is_reported_as_not_applied_to_the_device() = runTest(dispatcher) {
        val library = FakeLibrary(listOf(turboGame(GameProfile(performanceMode = PerformanceMode.BATTERY_SAVER))))
        val vm = viewModel(library, FakeMetrics(snapshot()), FakeAvailability(AppAvailability.AVAILABLE), FakeLauncher())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val report = vm.uiState.value.report
        assertNotNull(report)
        assertEquals(0, report!!.deviceSettingsApplied)
        assertFalse(report.settings.single { it.key == SettingKey.PERFORMANCE_MODE }.applied)
    }

    @Test
    fun cpu_and_gpu_stay_unavailable_and_are_never_estimated() = runTest(dispatcher) {
        val library = FakeLibrary(listOf(turboGame()))
        val vm = viewModel(library, FakeMetrics(snapshot()), FakeAvailability(AppAvailability.AVAILABLE), FakeLauncher())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val cpu = vm.uiState.value.snapshot!!.cpuUsagePercent
        assertTrue(cpu is Reading.Unavailable)
        assertEquals(UnavailableCause.NO_PUBLIC_API, (cpu as Reading.Unavailable).cause)
    }

    @Test
    fun failed_refresh_keeps_the_last_good_snapshot_and_says_so() = runTest(dispatcher) {
        val metrics = FakeMetrics(snapshot())
        val library = FakeLibrary(listOf(turboGame()))
        val vm = viewModel(library, metrics, FakeAvailability(AppAvailability.AVAILABLE), FakeLauncher())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        val firstSnapshot = vm.uiState.value.snapshot

        metrics.fail = true
        vm.refreshMetrics()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.metricsFailed)
        assertEquals(firstSnapshot, vm.uiState.value.snapshot)
        assertFalse(vm.uiState.value.sampling)
    }

    @Test
    fun launch_is_refused_when_the_app_cannot_start() = runTest(dispatcher) {
        val launcher = FakeLauncher()
        val library = FakeLibrary(listOf(turboGame()))
        val vm = viewModel(library, FakeMetrics(snapshot()), FakeAvailability(AppAvailability.NOT_INSTALLED), launcher)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.launch()
        advanceUntilIdle()

        assertEquals(0, launcher.calls)
        assertTrue(library.launches.isEmpty())
        assertEquals(LaunchOutcome.Unavailable(AppAvailability.NOT_INSTALLED), vm.uiState.value.launchOutcome)
    }

    @Test
    fun successful_launch_is_recorded_in_history() = runTest(dispatcher) {
        val launcher = FakeLauncher()
        val library = FakeLibrary(listOf(turboGame()))
        val vm = viewModel(library, FakeMetrics(snapshot()), FakeAvailability(AppAvailability.AVAILABLE), launcher)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.launch()
        advanceUntilIdle()

        assertEquals(1, launcher.calls)
        assertEquals(listOf("com.example.game" to 900L), library.launches)
        assertTrue(vm.uiState.value.launchOutcome is LaunchOutcome.Started)
    }
}
