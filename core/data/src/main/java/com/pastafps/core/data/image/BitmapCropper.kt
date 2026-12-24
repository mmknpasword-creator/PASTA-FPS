package com.pastafps.core.data.image

import android.graphics.Bitmap
import com.pastafps.core.model.translator.BitmapImage
import com.pastafps.core.model.translator.CapturedImage
import com.pastafps.core.model.translator.ImageCropper
import com.pastafps.core.model.translator.PixelRect
import com.pastafps.core.model.translator.fitWithin

/**
 * Crops a captured frame. The result is always a separate bitmap, so releasing the crop never
 * recycles the original frame, even when the region covers the whole frame.
 */
class BitmapCropper : ImageCropper {

    override fun crop(image: CapturedImage, region: PixelRect): CapturedImage {
        val source = (image as? BitmapImage)?.bitmap
            ?: throw IllegalArgumentException("unsupported image type")
        val clamped = region.fitWithin(source.width, source.height)
            ?: throw IllegalArgumentException("region too small")
        val cropped = Bitmap.createBitmap(source, clamped.left, clamped.top, clamped.width, clamped.height)
        return if (cropped === source) {
            BitmapImage(source.copy(Bitmap.Config.ARGB_8888, false))
        } else {
            BitmapImage(cropped)
        }
    }
}
