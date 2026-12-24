package com.pastafps.core.model.metrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** NOT RUN: no compiler available. */
class DeviceMetricsTest {

    @Test
    fun thermal_codes_map_in_platform_order() {
        assertEquals(ThermalLevel.NONE, thermalLevelFromCode(0))
        assertEquals(ThermalLevel.MODERATE, thermalLevelFromCode(2))
        assertEquals(ThermalLevel.SHUTDOWN, thermalLevelFromCode(6))
    }

    @Test
    fun unknown_thermal_codes_are_not_guessed() {
        assertNull(thermalLevelFromCode(-1))
        assertNull(thermalLevelFromCode(7))
    }

    @Test
    fun battery_percentage_is_derived_and_invalid_inputs_are_rejected() {
        assertEquals(50, batteryLevelPercent(50, 100))
        assertEquals(100, batteryLevelPercent(150, 100))
        assertNull(batteryLevelPercent(-1, 100))
        assertNull(batteryLevelPercent(50, 0))
    }

    @Test
    fun battery_temperature_converts_tenths_of_a_degree() {
        assertEquals(31.5f, batteryTemperatureCelsius(315), 0.001f)
    }

    @Test
    fun charging_statuses_are_charging_and_full_only() {
        assertEquals(true, isChargingStatus(2))
        assertEquals(true, isChargingStatus(5))
        assertEquals(false, isChargingStatus(3))
    }

    @Test
    fun memory_used_is_total_minus_available() {
        assertEquals(700L, MemoryReading(totalBytes = 1000L, availableBytes = 300L, lowMemory = false).usedBytes)
    }
}
