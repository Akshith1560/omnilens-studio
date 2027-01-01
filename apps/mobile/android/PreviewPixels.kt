package studio.omnilens.engine

import java.io.IOException

object PreviewPixels {
    fun interface Decoder<T> {
        @Throws(IOException::class) fun decode(limit: Int): T
    }

    @JvmStatic @Throws(IOException::class)
    fun <T> open(reference: Boolean, constrained: Boolean, decoder: Decoder<T>): T {
        val limit = if (reference) 320 else if (constrained) 800 else 1600
        return try {
            decoder.decode(limit)
        } catch (_: OutOfMemoryError) {
            // Reopen once with at most one quarter of the initial pixel budget.
            decoder.decode(limit / 2)
        }
    }

    @JvmStatic fun divider(touch: Float, left: Float, right: Float) = maxOf(left, minOf(touch, right))

    private fun channel(x: Float) = maxOf(0, minOf(255, Math.round(x)))
    private fun component(pixel: Int, shift: Int) = (pixel shr shift) and 255
    private fun average(a: Int, b: Int, c: Int, d: Int, shift: Int) =
        (component(a, shift) + component(b, shift) + component(c, shift) + component(d, shift)) * .25f

    @JvmStatic fun edit(pixels: IntArray, width: Int, ev: Float, saturation: Float, film: Float, detail: Float) {
        edit(if (detail == 0f) pixels else pixels.clone(), pixels, pixels.size, width, ev, saturation, film, detail)
    }

    @JvmStatic fun edit(src: IntArray, pixels: IntArray, length: Int, width: Int,
                        ev: Float, saturation: Float, film: Float, detail: Float) {
        val gain = Math.pow(2.0, ev / 2.2).toFloat()
        for (i in 0 until length) {
            val p = src[i]
            var r = component(p, 16).toFloat()
            var g = component(p, 8).toFloat()
            var b = component(p, 0).toFloat()
            if (detail > 0 && i >= width && i + width < length && i % width > 0 && i % width < width - 1) {
                val left = src[i - 1]
                val right = src[i + 1]
                val up = src[i - width]
                val down = src[i + width]
                r += detail * (r - average(left, right, up, down, 16))
                g += detail * (g - average(left, right, up, down, 8))
                b += detail * (b - average(left, right, up, down, 0))
            }
            val y = .2126f * r + .7152f * g + .0722f * b
            r = channel(gain * (y + saturation * (r - y))).toFloat()
            g = channel(gain * (y + saturation * (g - y))).toFloat()
            b = channel(gain * (y + saturation * (b - y))).toFloat()
            val red = channel(r * (1 - .4f * film * b / 255 * (1 - g / 255)))
            val green = channel(g * (1 - .2f * film * r / 255 * (1 - b / 255)))
            pixels[i] = (p and 0xff000000.toInt()) or (red shl 16) or (green shl 8) or channel(b)
        }
    }
}
