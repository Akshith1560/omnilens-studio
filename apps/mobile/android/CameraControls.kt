package studio.omnilens.engine

import kotlin.math.abs
import kotlin.math.ceil

object Zoom {
    @JvmStatic fun limit(requested: Float, hardware: Float): Float =
        if (!requested.isFinite() || !hardware.isFinite()) 1f
        else minOf(requested, hardware).coerceIn(1f, 2f)

    // Round up so integer truncation never exceeds the requested magnification.
    @JvmStatic fun inset(length: Int, ratio: Float): Int =
        (length - ceil(length / limit(ratio, 2f).toDouble()).toInt()) / 2
}

class JpegRotation {
    private var quadrant = -1

    fun reset() { quadrant = -1 }

    fun update(degrees: Int) {
        if (degrees !in 0..359) return
        if (quadrant >= 0) {
            val distance = abs(degrees - quadrant)
            // Five degrees of hysteresis on either side of the diagonal.
            if (minOf(distance, 360 - distance) < 50) return
        }
        quadrant = ((degrees + 45) / 90 * 90) % 360
    }

    fun rear(sensor: Int) = (sensor + maxOf(0, quadrant)) % 360
}

class AutoShutter {
    private var first = -1L
    private var last = -1L
    private var enabled = false

    fun armed() = enabled
    fun arm(value: Boolean) {
        enabled = value
        reset()
    }

    fun reset() {
        first = -1L
        last = -1L
    }

    fun update(now: Long, intersection: Int, union: Int): Boolean {
        if (!enabled || union < 64 || intersection > union || 100L * intersection < 95L * union) {
            reset()
            return false
        }
        if (first < 0 || now < last || now - last > 350) first = now
        last = now
        if (now - first < 600) return false
        arm(false)
        return true
    }
}
