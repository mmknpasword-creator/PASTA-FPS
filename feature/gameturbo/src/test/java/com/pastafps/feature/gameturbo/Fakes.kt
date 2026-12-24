package com.pastafps.feature.gameturbo

import android.content.Intent
import com.pastafps.core.common.AppResult
import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.GameLauncher
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.capture.CaptureResult
import com.pastafps.core.model.capture.ScreenCaptureGateway
import com.pastafps.core.model.launch.AppAvailability
import com.pastafps.core.model.metrics.BatteryReading
import com.pastafps.core.model.metrics.DeviceInfo
import com.pastafps.core.model.metrics.DeviceMetricsSource
import com.pastafps.core.model.metrics.DeviceSnapshot
import com.pastafps.core.model.metrics.MemoryReading
import com.pastafps.core.model.metrics.Reading
import com.pastafps.core.model.metrics.ThermalLevel
import com.pastafps.core.model.metrics.UnavailableCause
import com.pastafps.core.model.translator.CapturedImage
import com.pastafps.core.model.translator.DetectionResult
import com.pastafps.core.model.translator.ImageCropper
import com.pastafps.core.model.translator.LanguageDetector
import com.pastafps.core.model.translator.OcrResult
import com.pastafps.core.model.translator.PixelRect
import com.pastafps.core.model.translator.TextRecognizer
import com.pastafps.core.model.translator.Translator
import com.pastafps.core.model.translator.TranslationResult
import com.pastafps.core.model.translator.TranslatorFailure
import com.pastafps.core.model.translator.TranslatorLanguages
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Test double for a captured frame. Records release so cleanup can be asserted. */
class FakeImage(override val width: Int = 1080, override val height: Int = 2400) : CapturedImage {
    var released = false
    override fun release() {
        released = true
    }
}

class FakeLibrary(initial: List<LibraryGame> = emptyList()) : GameLibraryRepository {
    val games = MutableStateFlow(initial)
    val launches = mutableListOf<Pair<String, Long>>()

    override fun observeLibrary(): Flow<List<LibraryGame>> = games
    override fun observeGame(packageName: String): Flow<LibraryGame?> =
        games.map { list -> list.firstOrNull { it.packageName == packageName } }

    override suspend fun addGame(packageName: String, label: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun removeGame(packageName: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun setFavorite(packageName: String, favorite: Boolean): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun updateProfile(packageName: String, profile: GameProfile): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun recordLaunch(packageName: String, atEpochMillis: Long): AppResult<Unit> {
        launches += packageName to atEpochMillis
        return AppResult.Success(Unit)
    }
}

class FakeLauncher : GameLauncher {
    var calls = 0
    override fun launch(packageName: String): AppResult<Unit> {
        calls++
        return AppResult.Success(Unit)
    }
}

class FakeAvailability(var status: AppAvailability) : AppAvailabilityChecker {
    override suspend fun check(packageName: String): AppAvailability = status
}

/** Returns a configured snapshot, or throws when [fail] is set. */
class FakeMetrics(var next: DeviceSnapshot? = null) : DeviceMetricsSource {
    var fail = false
    override suspend fun sample(): DeviceSnapshot {
        if (fail) throw IllegalStateException("sensor read failed")
        return checkNotNull(next)
    }
}

class FakeCapture(var result: CaptureResult = CaptureResult.Failed(com.pastafps.core.model.capture.CaptureFailure.CONSENT_DENIED)) :
    ScreenCaptureGateway {
    var captureCalls = 0
    override fun consentIntent(): Intent = Intent()
    override suspend fun capture(resultCode: Int, consent: Intent): CaptureResult {
        captureCalls++
        return result
    }
}

class FakeCropper : ImageCropper {
    var cropCalls = 0
    var lastRegion: PixelRect? = null
    var lastCropped: FakeImage? = null
    override fun crop(image: CapturedImage, region: PixelRect): CapturedImage {
        cropCalls++
        lastRegion = region
        return FakeImage(region.width, region.height).also { lastCropped = it }
    }
}

class FakeRecognizer(private val textByTag: Map<String, String>) : TextRecognizer {
    var released = false
    override val supportedLanguages: Set<String> = TranslatorLanguages.ocrSources
    override suspend fun recognize(image: CapturedImage, languageTag: String): OcrResult =
        OcrResult.Text(textByTag[languageTag].orEmpty())
    override fun release() {
        released = true
    }
}

class FakeDetector : LanguageDetector {
    override suspend fun detect(text: String): DetectionResult = DetectionResult.Detected("en")
    override fun release() {}
}

class FakeTranslator : Translator {
    override suspend fun translate(text: String, sourceTag: String, targetTag: String): TranslationResult =
        TranslationResult.Translated("مرحبا")
    override fun release() {}
}

fun turboGame(profile: GameProfile = GameProfile()) = LibraryGame(
    packageName = "com.example.game",
    label = "Example",
    addedAt = 0L,
    isFavorite = false,
    profile = profile,
    categoryName = null,
    lastLaunchedAt = null,
    launchCount = 0,
)

fun snapshot(cpu: Reading<Float> = Reading.Unavailable(UnavailableCause.NO_PUBLIC_API)) = DeviceSnapshot(
    takenAtMillis = 1_000L,
    device = DeviceInfo("TestMaker", "TestModel", "14", 34),
    memory = Reading.Measured(MemoryReading(totalBytes = 8_000L, availableBytes = 3_000L, lowMemory = false)),
    battery = Reading.Measured(BatteryReading(levelPercent = 80, charging = false, temperatureCelsius = 31.5f)),
    thermal = Reading.Measured(ThermalLevel.NONE),
    displayRefreshHz = Reading.Measured(120f),
    cpuUsagePercent = cpu,
    gpuUsagePercent = Reading.Unavailable(UnavailableCause.NO_PUBLIC_API),
    framesPerSecond = Reading.Unavailable(UnavailableCause.NO_PUBLIC_API),
)
