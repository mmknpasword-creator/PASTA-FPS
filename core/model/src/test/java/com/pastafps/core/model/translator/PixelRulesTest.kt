package com.pastafps.core.model.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** NOT RUN: no compiler available. */
class PixelRulesTest {

    @Test
    fun selection_inside_frame_is_kept_unchanged() {
        val r = PixelRect(10, 10, 200, 100).fitWithin(1080, 2400)
        assertEquals(PixelRect(10, 10, 200, 100), r)
    }

    @Test
    fun selection_outside_frame_is_clamped() {
        val r = PixelRect(-50, 2300, 2000, 3000).fitWithin(1080, 2400)
        assertEquals(PixelRect(0, 2300, 1080, 2400), r)
    }

    @Test
    fun selection_smaller_than_minimum_is_rejected() {
        assertNull(PixelRect(0, 0, MIN_SELECTION_PX - 1, 200).fitWithin(1080, 2400))
    }

    @Test
    fun inverted_selection_is_rejected() {
        assertNull(PixelRect(300, 300, 100, 100).fitWithin(1080, 2400))
    }

    @Test
    fun all_black_samples_are_detected_as_blocked_capture() {
        assertTrue(isMostlyBlack(IntArray(100) { 0xFF000000.toInt() }))
    }

    @Test
    fun bright_content_is_not_mistaken_for_black_frame() {
        assertFalse(isMostlyBlack(IntArray(100) { 0xFFFFFFFF.toInt() }))
    }

    @Test
    fun empty_sample_is_unknown_not_black() {
        assertFalse(isMostlyBlack(IntArray(0)))
    }
}
