package com.pastafps.core.model.launch

import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveAvailabilityTest {
    @Test
    fun missing_package_is_not_installed_even_if_other_flags_are_set() {
        assertEquals(AppAvailability.NOT_INSTALLED, resolveAvailability(false, true, false, true))
    }

    @Test
    fun disabled_by_manifest_or_by_user_setting_is_disabled() {
        assertEquals(AppAvailability.DISABLED, resolveAvailability(true, false, false, true))
        assertEquals(AppAvailability.DISABLED, resolveAvailability(true, true, true, true))
    }

    @Test
    fun installed_enabled_app_without_launcher_intent_is_not_launchable() {
        assertEquals(AppAvailability.NOT_LAUNCHABLE, resolveAvailability(true, true, false, false))
    }

    @Test
    fun installed_enabled_app_with_launcher_intent_is_available() {
        assertEquals(AppAvailability.AVAILABLE, resolveAvailability(true, true, false, true))
    }
}
