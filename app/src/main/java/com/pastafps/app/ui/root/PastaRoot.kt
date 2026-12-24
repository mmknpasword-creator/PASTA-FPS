package com.pastafps.app.ui.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pastafps.app.R
import com.pastafps.app.di.AppContainer
import com.pastafps.app.ui.home.PastaHomeScreen
import com.pastafps.core.designsystem.theme.PastaColors
import com.pastafps.feature.gamingspace.GamingSpaceViewModel
import com.pastafps.feature.gamingspace.focus.GameFocusDependencies
import com.pastafps.feature.gameturbo.ui.GameTurboScreen
import com.pastafps.feature.shizuku.ui.ShizukuControlScreen
import com.pastafps.feature.shizuku.ui.ShizukuControlViewModel
import androidx.activity.compose.BackHandler
import com.pastafps.feature.gamingspace.ui.GamingSpaceScreen

/** Top-level shell. Two tabs for now; more modules are added as their phases complete. */
@Composable
fun PastaRoot(container: AppContainer) {
    var tab by rememberSaveable { mutableStateOf(TAB_GAMING_SPACE) }
    // Game Turbo is a full-screen route that sits above the tabs. Back returns to Game Focus.
    var turboPackage by rememberSaveable { mutableStateOf<String?>(null) }
    var showShizuku by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = turboPackage != null || showShizuku) {
        if (turboPackage != null) turboPackage = null else showShizuku = false
    }
    val openTurbo = turboPackage
    if (openTurbo != null) {
        GameTurboScreen(
            packageName = openTurbo,
            dependencies = container.gameTurbo,
            iconProvider = container.appIcons,
            onBack = { turboPackage = null },
        )
        return
    }

    // Shizuku Control is opened only by the user. Its monitor starts and stops with this screen.
    if (showShizuku) {
        val shizukuViewModel: ShizukuControlViewModel = viewModel(
            key = "shizuku-control",
            factory = remember(container) {
                ShizukuControlViewModel.factory(container.shizukuMonitor, container.shizukuRunner, container.shizukuAudit)
            },
        )
        DisposableEffect(shizukuViewModel) {
            shizukuViewModel.start()
            onDispose { shizukuViewModel.stop() }
        }
        ShizukuControlScreen(viewModel = shizukuViewModel, onBack = { showShizuku = false })
        return
    }

    val gamingViewModel = viewModel<GamingSpaceViewModel>(
        factory = remember(container) {
            GamingSpaceViewModel.factory(
                library = container.gameLibrary,
                categories = container.categories,
                installedApps = container.installedApps,
                launchUseCase = container.launchUseCase,
            )
        },
    )

    val focusDependencies = remember(container) {
        GameFocusDependencies(
            library = container.gameLibrary,
            categories = container.categories,
            availability = container.availabilityChecker,
            launchUseCase = container.launchUseCase,
            tracker = container.gameSessions,
        )
    }

    Scaffold(
        containerColor = PastaColors.Black,
        bottomBar = {
            NavigationBar(containerColor = PastaColors.Charcoal) {
                NavigationBarItem(
                    selected = tab == TAB_GAMING_SPACE,
                    onClick = { tab = TAB_GAMING_SPACE },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_gaming_space)) },
                )
                NavigationBarItem(
                    selected = tab == TAB_OVERVIEW,
                    onClick = { tab = TAB_OVERVIEW },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_overview)) },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                TAB_GAMING_SPACE -> GamingSpaceScreen(
                    viewModel = gamingViewModel,
                    iconProvider = container.appIcons,
                    focusDependencies = focusDependencies,
                    onOpenTurbo = { packageName -> turboPackage = packageName },
                )
                else -> PastaHomeScreen(onOpenShizuku = { showShizuku = true })
            }
        }
    }
}

private const val TAB_GAMING_SPACE = 0
private const val TAB_OVERVIEW = 1
