package studio.omnilens.engine

import java.util.Arrays

object FramePresets {
    @JvmField val LABELS = arrayOf("Full preview", "9:16", "4:5", "3:4", "1:1", "16:9")
    val ratios = doubleArrayOf(0.0, 9.0/16, 4.0/5, 3.0/4, 1.0, 16.0/9)
}

class FrameWindow(@JvmField val preset: Int, width: Int, height: Int) {
    @JvmField val insetX: Float
    @JvmField val insetY: Float
    init {
        val aspect = width.toDouble() / height
        val ratio = if (preset == 0) aspect else FramePresets.ratios[preset]
        insetX = (maxOf(0.0, 1 - ratio / aspect) / 2).toFloat()
        insetY = (maxOf(0.0, 1 - aspect / ratio) / 2).toFloat()
    }

    // Symmetric margins preserve the scoring area when mirrored.
    fun mask(pixels: IntArray, width: Int) {
        if (preset == 0) return
        val height = pixels.size / width
        val dx = Math.round(width * insetX)
        val dy = Math.round(height * insetY)
        Arrays.fill(pixels, 0, dy * width, 0)
        Arrays.fill(pixels, (height - dy) * width, pixels.size, 0)
        if (dx == 0) return
        for (row in dy until height - dy) {
            val i = row * width
            Arrays.fill(pixels, i, i + dx, 0)
            Arrays.fill(pixels, i + width - dx, i + width, 0)
        }
    }
}
