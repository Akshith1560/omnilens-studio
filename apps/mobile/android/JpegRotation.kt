package studio.omnilens.engine

class JpegRotation {
    private var quadrant = -1
    fun reset() { quadrant = -1 }

    fun update(degrees: Int) {
        if (degrees !in 0..359) return
        if (quadrant >= 0) {
            val distance = kotlin.math.abs(degrees - quadrant)
            // Keep five degrees of hysteresis on either side of each diagonal.
            if (minOf(distance, 360 - distance) < 50) return
        }
        quadrant = ((degrees + 45) / 90 * 90) % 360
    }

    fun rear(sensor: Int) = (sensor + maxOf(0, quadrant)) % 360
}
