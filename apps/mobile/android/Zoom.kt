@file:JvmName("Zoom")
package studio.omnilens.engine

fun limit(requested: Float, hardware: Float): Float {
    if (!requested.isFinite() || !hardware.isFinite()) return 1f
    return maxOf(1f, minOf(2f, requested, hardware))
}

fun presets(hardware: Float): FloatArray {
    val cap = limit(2f, hardware)
    var hundredths = Math.round(cap * 100)
    if (hundredths / 100f > cap) hundredths--
    val last = hundredths / 100f
    return when {
        last <= 1f -> floatArrayOf(1f)
        last <= 1.5f -> floatArrayOf(1f, last)
        else -> floatArrayOf(1f, 1.5f, last)
    }
}

// Round the crop size up so effective magnification stays within the cap.
fun inset(length: Int, ratio: Float): Int =
    (length - kotlin.math.ceil(length / limit(ratio, 2f).toDouble()).toInt()) / 2
