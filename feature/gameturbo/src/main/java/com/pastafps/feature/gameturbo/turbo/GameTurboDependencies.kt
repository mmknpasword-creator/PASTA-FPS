package com.pastafps.feature.gameturbo.turbo

import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.capture.ScreenCaptureGateway
import com.pastafps.core.model.launch.GameSessionTracker
import com.pastafps.core.model.launch.LaunchGameUseCase
import com.pastafps.core.model.metrics.DeviceMetricsSource
import com.pastafps.core.model.translator.ImageCropper
import com.pastafps.core.model.translator.TranslationPipeline

/** Everything Game Turbo needs. Built once in the app module from the container. */
class GameTurboDependencies(
    val library: GameLibraryRepository,
    val metrics: DeviceMetricsSource,
    val availability: AppAvailabilityChecker,
    val launchUseCase: LaunchGameUseCase,
    val tracker: GameSessionTracker,
    val capture: ScreenCaptureGateway,
    val cropper: ImageCropper,
    val pipeline: TranslationPipeline,
)
