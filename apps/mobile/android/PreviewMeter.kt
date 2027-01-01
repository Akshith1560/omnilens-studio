package studio.omnilens.engine

class PreviewMeter {
    @JvmField val bins = Array(3) { IntArray(64) }
    @JvmField var count = 0
    @JvmField var high = 0
    @JvmField var low = 0
    @JvmField var peak = 0

    /** Reuse the source buffer for the clipping indicator overlay. */
    fun measure(pixels: IntArray, width: Int, window: FrameWindow) {
        window.mask(pixels, width)
        for (channel in bins) java.util.Arrays.fill(channel, 0)
        count = 0
        high = 0
        low = 0
        peak = 0
        for (i in pixels.indices) {
            val p = pixels[i]
            pixels[i] = 0
            if ((p ushr 24) == 0) continue
            count++
            val r = (p ushr 16) and 255
            val g = (p ushr 8) and 255
            val b = p and 255
            bins[0][r shr 2]++
            bins[1][g shr 2]++
            bins[2][b shr 2]++
            val x = i % width
            val y = i / width
            val brightest = maxOf(r, maxOf(g, b))
            if (brightest >= 250) {
                high++
                if ((x + y) % 6 < 2) pixels[i] = 0xe0ff9922.toInt()
            } else if (brightest <= 5) {
                low++
                if (x % 4 == 0 && y % 4 == 0) pixels[i] = 0xff40eaff.toInt()
            }
        }
        for (channel in bins) for (value in channel) peak = maxOf(peak, value)
    }
}
