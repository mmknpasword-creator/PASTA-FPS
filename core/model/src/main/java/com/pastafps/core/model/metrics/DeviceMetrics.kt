package com.pastafps.core.model.metrics

/**
 * A value that was actually read from the system, or a reason it could not be read.
 * There is deliberately no default or estimated value: an unavailable metric is always Unavailable.
 */
sealed interface Reading<out T> {
    data class Measured<out T>(val value: T) : Reading<T>
    data class Unavailable(val cause: UnavailableCause) : Reading<Nothing>
}

enum class UnavailableCause {
    /** No public Android API gives PASTA FPS this value (CPU load, GPU load, frame rate). */
    NO_PUBLIC_API,

    /** The API exists but needs a newer Android release than this device runs. */
    REQUIRES_NEWER_ANDROID,

    /** The system returned no value (for example no battery broadcast was available). */
    NOT_READABLE,
}

data class MemoryReading(
    val totalBytes: Long,
    val availableBytes: Long,
    val lowMemory: Boolean,
) {
    val usedBytes: Long get() = totalBytes - availableBytes
}

data class BatteryReading(
    val levelPercent: Int,
    val charging: Boolean,
    /** Null when the device does not report battery temperature. */
    val temperatureCelsius: Float?,
)

/** Same ordering as android.os.PowerManager thermal status codes 0..6. */
enum class ThermalLevel { NONE, LIGHT, MODERATE, SEVERE, CRITICAL, EMERGENCY, SHUTDOWN }

data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
)

/** One on-demand sample. Nothing here is polled or cached between user refreshes. */
data class DeviceSnapshot(
    val takenAtMillis: Long,
    val device: DeviceInfo,
    val memory: Reading<MemoryReading>,
    val battery: Reading<BatteryReading>,
    val thermal: Reading<ThermalLevel>,
    val displayRefreshHz: Reading<Float>,
    val cpuUsagePercent: Reading<Float>,
    val gpuUsagePercent: Reading<Float>,
    val framesPerSecond: Reading<Float>,
)

interface DeviceMetricsSource {
    suspend fun sample(): DeviceSnapshot
}

/** Maps a PowerManager thermal status code to a level. Unknown codes return null. */
fun thermalLevelFromCode(code: Int): ThermalLevel? = ThermalLevel.entries.getOrNull(code)

/** Battery percentage from BatteryManager EXTRA_LEVEL and EXTRA_SCALE. Invalid inputs return null. */
fun batteryLevelPercent(level: Int, scale: Int): Int? =
    if (level < 0 || scale <= 0) null else (level * 100 / scale).coerceIn(0, 100)

/** BatteryManager reports temperature in tenths of a degree Celsius. */
fun batteryTemperatureCelsius(tenthsOfDegree: Int): Float = tenthsOfDegree / 10f

/** BatteryManager.BATTERY_STATUS_CHARGING is 2 and BATTERY_STATUS_FULL is 5. */
fun isChargingStatus(status: Int): Boolean = status == 2 || status == 5
