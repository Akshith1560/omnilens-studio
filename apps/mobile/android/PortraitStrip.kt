package studio.omnilens.engine

/** Sample in output coordinates so adjacent strips share the same interpolation grid. */
internal object PortraitStrip {
    class Map(@JvmField val pixels: IntArray, @JvmField val w: Int, @JvmField val h: Int) {
        init {
            if (w < 1 || h < 1 || pixels.size.toLong() != w.toLong() * h) throw IllegalArgumentException()
        }
        fun sample(u: Float, v: Float, alphaOnly: Boolean): Int {
            val x = maxOf(0f, minOf((w-1).toFloat(), u*w-.5f))
            val y = maxOf(0f, minOf((h-1).toFloat(), v*h-.5f))
            val i = y.toInt()*w + x.toInt()
            val j = if (x.toInt() == w-1) i else i+1
            val row = if (y.toInt() == h-1) 0 else w
            val dx = x - x.toInt()
            val dy = y - y.toInt()
            var result = 0
            var shift = 24
            while (shift >= 0) {
                val top = ((pixels[i] ushr shift) and 255)*(1-dx) + ((pixels[j] ushr shift) and 255)*dx
                val bottom = ((pixels[i+row] ushr shift) and 255)*(1-dx) + ((pixels[j+row] ushr shift) and 255)*dx
                val value = Math.round(top*(1-dy) + bottom*dy)
                if (alphaOnly) return value
                result = result or (value shl shift)
                shift -= 8
            }
            return result
        }
    }

    @JvmStatic fun composite(p: Int, mask: Int, mode: Int, background: Int): Int {
        val alpha = ((p ushr 24)*mask + 127)/255
        if (mode == 1) return (alpha shl 24) or (p and 0xffffff)
        val bg = if (mode == 3) {
            val gray = Math.round(.213f*((p shr 16) and 255) + .715f*((p shr 8) and 255) + .072f*(p and 255))
            (p and 0xff000000.toInt()) or (gray * 0x010101)
        } else background
        val front = alpha*255
        val back = (bg ushr 24)*(255-alpha)
        val total = front + back
        if (total == 0) return 0
        var result = ((total+127)/255) shl 24
        for (channel in 0..2) {
            val shift = 8*channel
            val c = (((p shr shift) and 255)*front + ((bg shr shift) and 255)*back + total/2)/total
            result = result or (c shl shift)
        }
        return result
    }

    @JvmStatic fun apply(image: StripRenderer.Rows, width: Int, height: Int, mode: Int,
                         mask: Map, blur: Map?, jpeg: Boolean) {
        if (mode == 2 && blur == null) throw IllegalArgumentException("Missing blur map")
        val rows = maxOf(1, 262144/width)
        val strip = IntArray(width * minOf(height, rows))
        var y = 0
        while (y < height) {
            val count = minOf(rows, height-y)
            image.read(strip, y, count)
            for (j in 0 until count) {
                val v = (y+j+.5f)/height
                for (x in 0 until width) {
                    val u = (x+.5f)/width
                    val i = j*width+x
                    val bg = if (mode == 2 && blur != null) blur.sample(u, v, false) else 0
                    strip[i] = composite(strip[i], mask.sample(u, v, true), mode, bg)
                }
            }
            if (jpeg) StripRenderer.whiteMatte(strip, 0, count*width)
            image.write(strip, 0, y, count)
            y += count
        }
    }
}
