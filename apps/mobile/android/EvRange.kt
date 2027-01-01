package studio.omnilens.engine

/** Bound Camera2 exposure compensation to four stops in either direction. */
class EvRange(lower: Int, upper: Int, numerator: Int, denominator: Int) {
    @JvmField val min: Int
    @JvmField val max: Int
    @JvmField val step: Double

    init {
        val valid = lower <= 0 && upper >= 0 && numerator > 0 && denominator > 0
        // Integer division keeps the endpoints exact for third-stop sensors.
        val limit = if (valid) minOf(Int.MAX_VALUE / 2L, 4L * denominator / numerator).toInt() else 0
        min = if (valid) maxOf(-limit, lower) else 0
        max = if (valid) minOf(limit, upper) else 0
        step = if (valid) numerator.toDouble() / denominator else 0.0
    }

    fun clamp(index: Int) = maxOf(min, minOf(max, index))
    fun supported() = min < max
    fun fromProgress(progress: Int) = clamp(progress + min)
    fun progress(index: Int) = clamp(index) - min
}
