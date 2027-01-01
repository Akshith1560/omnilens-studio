package studio.omnilens.engine

/** Apply an edit with one original neighbor row on either side of each strip. */
internal object StripRenderer {
    interface Rows {
        fun read(pixels: IntArray, y: Int, height: Int)
        fun write(pixels: IntArray, offset: Int, y: Int, height: Int)
    }

    private const val RESERVE = 32L * 1024 * 1024

    @JvmStatic fun fits(width: Int, height: Int, free: Long): Boolean {
        val count = width.toLong() * height
        return width in 1..16384 && height in 1..16384 &&
            count <= 16_000_000 && free >= count * 8 + RESERVE
    }

    @JvmStatic fun fitsExport(width: Int, height: Int, free: Long, webp: Boolean) =
        fits(width, height, free) && (!webp || free >= 16L * width * height + RESERVE)

    @JvmStatic fun whiteMatte(pixels: IntArray, start: Int, length: Int) {
        for (i in start until start + length) {
            val p = pixels[i]
            val a = p ushr 24
            if (a == 255) continue
            val bg = 255 * (255 - a) + 127
            val r = (((p ushr 16) and 255) * a + bg) / 255
            val g = (((p ushr 8) and 255) * a + bg) / 255
            val b = ((p and 255) * a + bg) / 255
            pixels[i] = 0xff000000.toInt() or (r shl 16) or (g shl 8) or b
        }
    }

    @JvmStatic fun beforeFilter(input: IntArray, pixels: IntArray, length: Int, width: Int,
                                state: EditHistory.State, look: ReferenceLook?) {
        val s = state.sliders ?: throw IllegalArgumentException("Missing sliders")
        PreviewPixels.edit(input, pixels, length, width, (s[0] - 50) * .06f,
            s[1] / 50f, s[2] / 100f, s[3] / 100f)
        look?.apply(pixels, state.match, length)
    }

    @JvmStatic fun render(image: Rows, width: Int, height: Int, state: EditHistory.State, look: ReferenceLook?) {
        val rows = maxOf(1, 262144 / width)
        val previous = IntArray(width)
        val input = IntArray(minOf(height, rows + 2) * width)
        val pixels = if (state.sliders[3] == 0) input else IntArray(input.size)
        var y = 0
        while (y < height) {
            val n = minOf(rows, height - y)
            val top = if (y == 0) 0 else 1
            val bottom = if (y + n == height) 0 else 1
            val length = (top + n + bottom) * width
            image.read(input, y - top, top + n + bottom)
            // Restore the original row overwritten by the last strip before sharpening.
            if (top != 0) System.arraycopy(previous, 0, input, 0, width)
            System.arraycopy(input, (top + n - 1) * width, previous, 0, width)
            beforeFilter(input, pixels, length, width, state, look)
            Filters.apply(pixels, state.filter, state.strength, length)
            image.write(pixels, top * width, y, n)
            y += n
        }
    }
}
