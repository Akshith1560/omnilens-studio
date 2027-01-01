package studio.omnilens.engine

import android.graphics.Bitmap

object LookSample {
    @JvmStatic fun extract(photo: Bitmap): DoubleArray? {
        val scale = minOf(1.0, 160.0 / maxOf(photo.width, photo.height))
        val width = maxOf(1, (photo.width * scale).toInt())
        val height = maxOf(1, (photo.height * scale).toInt())
        val scaled: Bitmap? = Bitmap.createScaledBitmap(photo, width, height, true)
        val small = scaled ?: throw IllegalStateException("Unable to scale reference")
        val pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        return ReferenceProfile.profile(pixels)
    }
}
