package studio.omnilens.engine

object Filters {
    // Requests belong to the UI thread. The worker observes cancellation.
    class PreviewQueue {
        private var latest = 0
        private var busy = false
        @Volatile private var closed = false
        fun cancelled() = closed
        fun request(strength: Int): Boolean {
            if (closed) return false
            latest = strength
            if (busy) return false
            busy = true
            return true
        }
        fun latest() = latest
        fun finish(rendered: Int): Boolean {
            busy = false
            return !closed && rendered == latest
        }
        fun close() { closed = true }
    }

    @JvmField val names = arrayOf("None", "Golden hour", "Glacier", "Faded film", "Noir", "Rose",
        "Forest", "Cinematic", "Sepia", "Cyanotype", "Ember", "Violet dusk", "Silver print")

    // Saturation, contrast, black offset and RGB tint.
    private val looks = arrayOf(
        floatArrayOf(1f,1f,0f,0f,0f,0f),
        floatArrayOf(1.16f,1.04f,4f,16f,5f,-18f),
        floatArrayOf(.88f,1.08f,0f,-12f,3f,18f),
        floatArrayOf(.76f,.81f,10f,7f,3f,-4f),
        floatArrayOf(0f,1.32f,-6f,0f,0f,0f),
        floatArrayOf(.92f,.94f,6f,18f,-5f,8f),
        floatArrayOf(1.22f,1.12f,-4f,-6f,9f,-8f),
        floatArrayOf(.82f,1.23f,-3f,-8f,5f,11f),
        floatArrayOf(0f,.96f,0f,30f,8f,-20f)
    )
    private val gradients = arrayOf(
        intArrayOf(0x031731,0x287e9b,0xe9fff9),
        intArrayOf(0x230c24,0xd95730,0xffedab),
        intArrayOf(0x141330,0x916ab9,0xffdecd),
        intArrayOf(0x101116,0x858585,0xfffcf3)
    )

    private fun mapped(a: Int, b: Int, shift: Int, f: Float, original: Int, mix: Float): Int {
        val low = (a shr shift) and 255
        val high = (b shr shift) and 255
        return channel(original + mix * (low + (high - low) * f - original))
    }

    @JvmStatic fun channel(value: Float) = maxOf(0, minOf(255, Math.round(value)))
    @JvmStatic fun thumbnail(base: IntArray, output: IntArray, index: Int, selected: Int, strength: Int) {
        System.arraycopy(base, 0, output, 0, base.size)
        apply(output, index, if (index == selected) strength else 100, base.size)
    }

    @JvmStatic fun apply(pixels: IntArray, index: Int, strength: Int) = apply(pixels, index, strength, pixels.size)
    @JvmStatic fun apply(pixels: IntArray, index: Int, strength: Int, length: Int) {
        if (index == 0 || strength == 0) return
        val mix = strength / 100f
        val ramp = if (index >= looks.size) gradients[index - looks.size] else null
        for (i in 0 until length) {
            val p = pixels[i]
            val r = (p shr 16) and 255
            val g = (p shr 8) and 255
            val b = p and 255
            val alpha = p and 0xff000000.toInt()
            pixels[i] = if (ramp != null) {
                val y = (2126*r + 7152*g + 722*b) / 10000f
                val j = if (y < 128) 0 else 1
                val f = if (j == 0) y / 128 else (y - 128) / 127
                val a = ramp[j]
                val z = ramp[j+1]
                alpha or (mapped(a,z,16,f,r,mix) shl 16) or
                    (mapped(a,z,8,f,g,mix) shl 8) or mapped(a,z,0,f,b,mix)
            } else {
                val t = looks[index]
                val y = .2126f*r + .7152f*g + .0722f*b
                val base = (y - 128)*t[1] + 128 + t[2]
                val s = t[0]*t[1]
                alpha or (channel(r + mix*(base + (r-y)*s + t[3] - r)) shl 16) or
                    (channel(g + mix*(base + (g-y)*s + t[4] - g)) shl 8) or
                    channel(b + mix*(base + (b-y)*s + t[5] - b))
            }
        }
    }
}
