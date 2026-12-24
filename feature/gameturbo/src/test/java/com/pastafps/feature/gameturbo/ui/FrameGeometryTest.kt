package com.pastafps.feature.gameturbo.ui

import com.pastafps.core.model.translator.PixelRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** NOT RUN: no compiler available. */
class FrameGeometryTest {

    @Test
    fun wide_box_letterboxes_horizontally() {
        // 400x300 image in 800x600 box: scale 2, no horizontal offset.
        val layout = fitLayout(800f, 600f, 400, 300)
        assertEquals(2f, layout.scale, 0.001f)
        assertEquals(0f, layout.offsetX, 0.001f)
        assertEquals(0f, layout.offsetY, 0.001f)
    }

    @Test
    fun tall_image_is_centered_with_horizontal_offset() {
        // 100x300 image in 800x600 box: scale = min(8, 2) = 2, width 200, offsetX = 300.
        val layout = fitLayout(800f, 600f, 100, 300)
        assertEquals(2f, layout.scale, 0.001f)
        assertEquals(300f, layout.offsetX, 0.001f)
    }

    @Test
    fun display_and_image_coordinates_are_inverse() {
        val layout = fitLayout(800f, 600f, 100, 300)
        assertEquals(10, layout.toImageX(layout.toDisplayX(10)))
        assertEquals(20, layout.toImageY(layout.toDisplayY(20)))
    }

    @Test
    fun drag_is_converted_to_frame_pixels() {
        // Image 400x300 in 800x600 box (scale 2). Display (100,100)-(300,250) = image (50,50)-(150,125).
        val rect = dragToFrameRect(100f to 100f, 300f to 250f, 800f, 600f, 400, 300)
        assertEquals(PixelRect(50, 50, 150, 125), rect)
    }

    @Test
    fun reversed_drag_is_normalized() {
        val rect = dragToFrameRect(300f to 250f, 100f to 100f, 800f, 600f, 400, 300)
        assertEquals(PixelRect(50, 50, 150, 125), rect)
    }

    @Test
    fun tiny_drag_is_rejected() {
        assertNull(dragToFrameRect(100f to 100f, 110f to 110f, 800f, 600f, 400, 300))
    }

    @Test
    fun invalid_geometry_is_rejected() {
        assertNull(dragToFrameRect(0f to 0f, 100f to 100f, 0f, 600f, 400, 300))
        assertNull(dragToFrameRect(0f to 0f, 100f to 100f, 800f, 600f, 0, 300))
    }
}
