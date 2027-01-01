package studio.omnilens.engine

object FocusAssist {
    @JvmField val COLORS = intArrayOf(0, 0xffff3344.toInt(), 0xff00ffff.toInt(), 0xffffff00.toInt())
    @JvmStatic fun distance(limit: Float, percent: Int): Float {
        if (!(limit > 0) || java.lang.Float.isInfinite(limit)) throw IllegalArgumentException()
        return limit * (maxOf(0, minOf(100, percent)) / 100f)
    }
    @JvmStatic fun mark(source: IntArray, marks: IntArray, w: Int, color: Int) {
        for (i in source.indices) {
            val p = source[i]
            source[i] = ((p shr 16) and 255) + 2 * ((p shr 8) and 255) + (p and 255)
        }
        for (i in w + 1 until source.size - w - 1) {
            if (i % w == 0 || i % w == w - 1 || marks[i] != 0) continue
            val laplace = 4 * source[i] - source[i-1] - source[i+1] - source[i-w] - source[i+w]
            if (Math.abs(laplace) >= 320) marks[i] = color
        }
    }
}
