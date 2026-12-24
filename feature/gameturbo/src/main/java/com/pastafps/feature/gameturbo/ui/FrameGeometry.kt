package com.pastafps.feature.gameturbo.ui

import com.pastafps.core.model.translator.PixelRect
import com.pastafps.core.model.translator.fitWithin
import kotlin.math.min

/** How a frame is letterboxed inside the preview box (ContentScale.Fit). Pure, so it can be tested. */
data class FitLayout(val scale: Float, val offsetX: Float, val offsetY: Float) {
    fun toDisplayX(imageX: Int): Float = offsetX + imageX * scale
    fun toDisplayY(imageY: Int): Float = offsetY + imageY * scale
    fun toImageX(displayX: Float): Int = ((displayX - offsetX) / scale).toInt()
    fun toImageY(displayY: Float): Int = ((displayY - offsetY) / scale).toInt()
}

fun fitLayout(boxWidth: Float, boxHeight: Float, imageWidth: Int, imageHeight: Int): FitLayout {
    val scale = min(boxWidth / imageWidth, boxHeight / imageHeight)
    return FitLayout(
        scale = scale,
        offsetX = (boxWidth - imageWidth * scale) / 2f,
        offsetY = (boxHeight - imageHeight * scale) / 2f,
    )
}

/**
 * Converts a drag gesture in display coordinates into a region in frame pixels.
 * Returns null when the result is smaller than the minimum selection.
 */
fun dragToFrameRect(
    start: Pair<Float, Float>,
    end: Pair<Float, Float>,
    boxWidth: Float,
    boxHeight: Float,
    imageWidth: Int,
    imageHeight: Int,
): PixelRect? {
    if (imageWidth <= 0 || imageHeight <= 0 || boxWidth <= 0f || boxHeight <= 0f) return null
    val layout = fitLayout(boxWidth, boxHeight, imageWidth, imageHeight)
    val rect = PixelRect(
        left = layout.toImageX(min(start.first, end.first)),
        top = layout.toImageY(min(start.second, end.second)),
        right = layout.toImageX(maxOf(start.first, end.first)),
        bottom = layout.toImageY(maxOf(start.second, end.second)),
    )
    return rect.fitWithin(imageWidth, imageHeight)
}
