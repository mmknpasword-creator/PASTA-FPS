package com.pastafps.core.model.focus

import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.PerformanceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusReportTest {

    @Test
    fun no_device_setting_is_reported_as_applied_for_any_performance_mode() {
        PerformanceMode.entries.forEach { mode ->
            val report = buildFocusReport(GameProfile(performanceMode = mode), categoryName = null)
            assertEquals("mode=$mode", 0, report.deviceSettingsApplied)
            val modeSetting = report.settings.single { it.key == SettingKey.PERFORMANCE_MODE }
            assertFalse("mode=$mode must not claim to be applied", modeSetting.applied)
            assertEquals(SettingScope.DEVICE, modeSetting.scope)
        }
    }

    @Test
    fun performance_mode_lists_the_real_reasons_it_is_not_applied() {
        val modeSetting = buildFocusReport(GameProfile(performanceMode = PerformanceMode.PERFORMANCE), null)
            .settings.single { it.key == SettingKey.PERFORMANCE_MODE }
        assertTrue(BlockReason.NEEDS_GAME_TURBO_RUNTIME in modeSetting.blockers)
        assertTrue(BlockReason.NEEDS_SUPPORTED_SYSTEM_CONTROL in modeSetting.blockers)
    }

    @Test
    fun category_and_notes_are_applied_inside_the_app_only() {
        val report = buildFocusReport(GameProfile(notes = "remember the controller"), categoryName = "Shooters")
        val category = report.settings.single { it.key == SettingKey.CATEGORY }
        val notes = report.settings.single { it.key == SettingKey.NOTES }

        assertTrue(category.applied)
        assertEquals(SettingScope.PASTA_FPS_ONLY, category.scope)
        assertEquals(SettingValue.Category("Shooters"), category.value)

        assertTrue(notes.applied)
        assertEquals(SettingValue.Notes("remember the controller"), notes.value)
    }
}
