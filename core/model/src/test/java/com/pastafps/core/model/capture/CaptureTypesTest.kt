package com.pastafps.core.model.capture

import org.junit.Assert.assertEquals
import org.junit.Test

/** NOT RUN: no compiler available. Guards the failure vocabulary the UI relies on. */
class CaptureTypesTest {
    @Test
    fun capture_failures_cover_consent_blank_frame_and_timeout() {
        val names = CaptureFailure.entries.map { it.name }.toSet()
        assertEquals(true, names.containsAll(setOf("CONSENT_DENIED", "BLANK_FRAME", "TIMEOUT")))
    }
}
