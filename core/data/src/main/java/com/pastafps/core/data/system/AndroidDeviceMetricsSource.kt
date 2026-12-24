package com.pastafps.core.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import com.pastafps.core.model.metrics.BatteryReading
import com.pastafps.core.model.metrics.DeviceInfo
import com.pastafps.core.model.metrics.DeviceMetricsSource
import com.pastafps.core.model.metrics.DeviceSnapshot
import com.pastafps.core.model.metrics.MemoryReading
import com.pastafps.core.model.metrics.Reading
import com.pastafps.core.model.metrics.ThermalLevel
import com.pastafps.core.model.metrics.UnavailableCause
import com.pastafps.core.model.metrics.batteryLevelPercent
import com.pastafps.core.model.metrics.batteryTemperatureCelsius
import com.pastafps.core.model.metrics.isChargingStatus
import com.pastafps.core.model.metrics.thermalLevelFromCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Reads only values that public Android APIs expose:
 *  - memory: ActivityManager.MemoryInfo
 *  - battery level, charging, temperature: sticky ACTION_BATTERY_CHANGED broadcast
 *  - thermal status: PowerManager.getCurrentThermalStatus (API 29+)
 *  - display refresh rate: Display.getRefreshRate
 *
 * CPU load, GPU load, and frame rate have no public API for third-party apps, so they are
 * always reported as Unavailable. They are never estimated.
 */
class AndroidDeviceMetricsSource(
    private val context: Context,
    private val io: CoroutineDispatcher,
    private val clock: () -> Long = System::currentTimeMillis,
) : DeviceMetricsSource {

    override suspend fun sample(): DeviceSnapshot = withContext(io) {
        DeviceSnapshot(
            takenAtMillis = clock(),
            device = DeviceInfo(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                androidRelease = Build.VERSION.RELEASE,
                sdkInt = Build.VERSION.SDK_INT,
            ),
            memory = readMemory(),
            battery = readBattery(),
            thermal = readThermal(),
            displayRefreshHz = readRefreshRate(),
            cpuUsagePercent = Reading.Unavailable(UnavailableCause.NO_PUBLIC_API),
            gpuUsagePercent = Reading.Unavailable(UnavailableCause.NO_PUBLIC_API),
            framesPerSecond = Reading.Unavailable(UnavailableCause.NO_PUBLIC_API),
        )
    }

    private fun readMemory(): Reading<MemoryReading> {
        val manager = context.getSystemService(ActivityManager::class.java)
            ?: return Reading.Unavailable(UnavailableCause.NOT_READABLE)
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        return Reading.Measured(MemoryReading(info.totalMem, info.availMem, info.lowMemory))
    }

    private fun readBattery(): Reading<BatteryReading> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return Reading.Unavailable(UnavailableCause.NOT_READABLE)
        val percent = batteryLevelPercent(
            level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
            scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
        ) ?: return Reading.Unavailable(UnavailableCause.NOT_READABLE)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val rawTemperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val temperature = if (rawTemperature == Int.MIN_VALUE) null else batteryTemperatureCelsius(rawTemperature)
        return Reading.Measured(BatteryReading(percent, isChargingStatus(status), temperature))
    }

    private fun readThermal(): Reading<ThermalLevel> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Reading.Unavailable(UnavailableCause.REQUIRES_NEWER_ANDROID)
        }
        val power = context.getSystemService(PowerManager::class.java)
            ?: return Reading.Unavailable(UnavailableCause.NOT_READABLE)
        val level = thermalLevelFromCode(power.currentThermalStatus)
            ?: return Reading.Unavailable(UnavailableCause.NOT_READABLE)
        return Reading.Measured(level)
    }

    private fun readRefreshRate(): Reading<Float> {
        val displays = context.getSystemService(DisplayManager::class.java)
            ?: return Reading.Unavailable(UnavailableCause.NOT_READABLE)
        val display: Display = displays.getDisplay(Display.DEFAULT_DISPLAY)
            ?: return Reading.Unavailable(UnavailableCause.NOT_READABLE)
        return Reading.Measured(display.refreshRate)
    }
}
