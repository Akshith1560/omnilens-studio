package android.graphics

/** Host double for uniform images. Records the dimensions requested by LookSample. */
class Bitmap(val width: Int, val height: Int, private val argb: Int) {
    companion object {
        var scaledWidth = 0
        var scaledHeight = 0
        var fail = false

        @JvmStatic fun createScaledBitmap(source: Bitmap, w: Int, h: Int, filter: Boolean): Bitmap? {
            if (!filter || w < 1 || h < 1) throw AssertionError()
            scaledWidth = w
            scaledHeight = h
            return if (fail) null else Bitmap(w, h, source.argb)
        }
    }

    fun getPixels(dest: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) {
        if (offset != 0 || stride != width || x != 0 || y != 0 || w != width ||
            h != height || dest.size != w * h) throw AssertionError()
        java.util.Arrays.fill(dest, argb)
    }
}
