package studio.omnilens.engine

object OverlayMath {
    @JvmStatic fun fraction(x: Float, width: Int) =
        if (width <= 0) .5f else maxOf(0f, minOf(1f, x/width))

    @JvmStatic fun mirror(pixels: IntArray, width: Int): IntArray {
        if (width <= 0 || pixels.size % width != 0) throw IllegalArgumentException()
        val flipped = IntArray(pixels.size)
        var row = 0
        while (row < pixels.size) {
            for (x in 0 until width) flipped[row+x] = pixels[row+width-1-x]
            row += width
        }
        return flipped
    }
}

object OverlaySides {
    @JvmField val LEFT = OverlayGeometry.Side(0, false, false)
    @JvmField val RIGHT = OverlayGeometry.Side(1, false, true)
    @JvmField val TOP = OverlayGeometry.Side(2, true, false)
    @JvmField val BOTTOM = OverlayGeometry.Side(3, true, true)
    @JvmStatic fun values() = arrayOf(LEFT, RIGHT, TOP, BOTTOM)
}

class OverlayGeometry {
    class Side(private val index: Int, @JvmField val horizontal: Boolean, @JvmField val reverse: Boolean) {
        fun ordinal() = index
        fun position(x: Float, y: Float, w: Int, h: Int) =
            if (horizontal) OverlayMath.fraction(y, h) else OverlayMath.fraction(x, w)
        fun bounds(position: Float, w: Int, h: Int, rect: FloatArray) {
            rect[0] = if (!horizontal && reverse) w*position else 0f
            rect[1] = if (horizontal && reverse) h*position else 0f
            rect[2] = if (!horizontal && !reverse) w*position else w.toFloat()
            rect[3] = if (horizontal && !reverse) h*position else h.toFloat()
        }
    }

    @JvmField var scale = 1f
    @JvmField var x = 0f
    @JvmField var y = 0f
    @JvmField var degrees = 0f
    fun rotate(delta: Float) {
        degrees = Math.IEEEremainder((degrees + delta).toDouble(), 360.0).toFloat()
    }
    fun settle() {
        val quarter = 90f * Math.round(degrees/90)
        if (Math.abs(degrees - quarter) <= 2) degrees = quarter
    }
    fun cover(width: Int, height: Int): Float {
        val radians = Math.toRadians(degrees.toDouble())
        val aspect = maxOf(width.toDouble()/height, height.toDouble()/width)
        return (Math.abs(Math.cos(radians)) + aspect*Math.abs(Math.sin(radians))).toFloat()
    }
    fun reset() {
        scale = 1f
        x = 0f
        y = 0f
        degrees = 0f
    }
    fun flip() {
        x = 1 - scale - x
        degrees = -degrees
    }
    fun move(oldX: Float, oldY: Float, newX: Float, newY: Float, factor: Float) {
        val next = maxOf(1f, minOf(2f, scale*factor))
        val ratio = next/scale
        x = maxOf(1-next, minOf(0f, newX-(oldX-x)*ratio))
        y = maxOf(1-next, minOf(0f, newY-(oldY-y)*ratio))
        scale = next
    }
}
