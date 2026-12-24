package com.pastafps.app.di

import android.content.Context
import com.pastafps.core.common.DispatcherProvider
import com.pastafps.core.common.StandardDispatchers
import com.pastafps.core.data.db.LibraryDatabase
import com.pastafps.core.data.library.RoomCategoryRepository
import com.pastafps.core.data.library.RoomGameLibraryRepository
import com.pastafps.core.data.platform.PackageAppIconProvider
import com.pastafps.core.data.platform.PackageGameLauncher
import com.pastafps.core.data.platform.PackageInstalledAppsRepository
import com.pastafps.core.model.AppIconProvider
import com.pastafps.core.model.CategoryRepository
import com.pastafps.core.model.GameLauncher
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.data.platform.PackageAppAvailabilityChecker
import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.InstalledAppsRepository
import com.pastafps.core.model.launch.GameSessionTracker
import com.pastafps.core.model.launch.InMemoryGameSessionTracker
import com.pastafps.core.model.launch.LaunchGameUseCase
import com.pastafps.core.data.capture.MediaProjectionCaptureGateway
import com.pastafps.core.data.image.BitmapCropper
import com.pastafps.core.data.ml.MlKitLanguageDetector
import com.pastafps.core.data.ml.MlKitTextRecognizer
import com.pastafps.core.data.ml.MlKitTranslator
import com.pastafps.core.data.system.AndroidDeviceMetricsSource
import com.pastafps.core.model.translator.TranslationPipeline
import com.pastafps.feature.gameturbo.turbo.GameTurboDependencies
import com.pastafps.feature.shizuku.domain.BoundedAuditLog
import com.pastafps.feature.shizuku.domain.ShizukuOperationRunner
import com.pastafps.feature.shizuku.platform.ShizukuMonitor
import com.pastafps.feature.shizuku.platform.ShizukuProcessRunner

/**
 * Manual dependency container. Created once by the Application class.
 * Database and PackageManager adapters are constructed lazily and shared by all screens.
 */
class AppContainer(appContext: Context) {
    val dispatchers: DispatcherProvider = StandardDispatchers

    private val database: LibraryDatabase by lazy { LibraryDatabase.create(appContext) }

    val gameLibrary: GameLibraryRepository by lazy {
        RoomGameLibraryRepository(database, dispatchers.io)
    }
    val categories: CategoryRepository by lazy {
        RoomCategoryRepository(database, dispatchers.io)
    }
    val installedApps: InstalledAppsRepository by lazy {
        PackageInstalledAppsRepository(appContext.packageManager, appContext.packageName, dispatchers.io)
    }
    val gameLauncher: GameLauncher by lazy { PackageGameLauncher(appContext) }
    val appIcons: AppIconProvider by lazy {
        PackageAppIconProvider(appContext.packageManager, dispatchers.io)
    }
    val availabilityChecker: AppAvailabilityChecker by lazy {
        PackageAppAvailabilityChecker(appContext.packageManager, dispatchers.io)
    }
    /** One tracker for the whole process; the future Game Turbo overlay will observe it. */
    val gameSessions: GameSessionTracker by lazy { InMemoryGameSessionTracker() }
    val launchUseCase: LaunchGameUseCase by lazy {
        LaunchGameUseCase(availabilityChecker, gameLauncher, gameLibrary, gameSessions)
    }

    // Game Turbo and its screen translator. ML Kit clients are created on first use and released per session.
    val deviceMetrics: AndroidDeviceMetricsSource by lazy {
        AndroidDeviceMetricsSource(appContext, dispatchers.io)
    }
    val screenCapture: MediaProjectionCaptureGateway by lazy { MediaProjectionCaptureGateway(appContext) }
    val imageCropper: BitmapCropper by lazy { BitmapCropper() }
    val translationPipeline: TranslationPipeline by lazy {
        TranslationPipeline(MlKitTextRecognizer(), MlKitLanguageDetector(), MlKitTranslator())
    }
    // Optional Shizuku integration. Nothing here runs until the Shizuku screen is opened.
    val shizukuMonitor: ShizukuMonitor by lazy { ShizukuMonitor(appContext) }
    val shizukuAudit: BoundedAuditLog by lazy { BoundedAuditLog() }
    val shizukuRunner: ShizukuOperationRunner by lazy {
        ShizukuOperationRunner(ShizukuProcessRunner(dispatchers.io, appContext.packageName), shizukuAudit)
    }

    val gameTurbo: GameTurboDependencies by lazy {
        GameTurboDependencies(
            library = gameLibrary,
            metrics = deviceMetrics,
            availability = availabilityChecker,
            launchUseCase = launchUseCase,
            tracker = gameSessions,
            capture = screenCapture,
            cropper = imageCropper,
            pipeline = translationPipeline,
        )
    }
}
