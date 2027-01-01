package studio.omnilens.engine

object CodecProbe {
    const val WIDTH = 256
    const val HEIGHT = 129
    @JvmStatic fun pattern(): IntArray {
        val pixels = IntArray(WIDTH * HEIGHT)
        for (y in 0 until HEIGHT) for (x in 0 until WIDTH) {
            val alpha = if (y == 0) 255 else x
            pixels[y * WIDTH + x] = (alpha shl 24) or (x shl 16) or
                ((y * 255 / (HEIGHT - 1)) shl 8) or ((x xor y) and 255)
        }
        return pixels
    }
    @JvmStatic fun differences(expected: IntArray, decoded: IntArray, width: Int, height: Int): Int {
        if (width != WIDTH || height != HEIGHT || expected.size != WIDTH * HEIGHT || decoded.size != expected.size)
            throw IllegalArgumentException("Unexpected decoded size")
        var count = 0
        for (i in expected.indices) {
            val a = expected[i]
            val b = decoded[i]
            if (a != b && ((a or b) ushr 24) != 0) count++
        }
        return count
    }
}
