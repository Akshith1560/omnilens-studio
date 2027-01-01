@file:JvmName("AnalysisPace")
package studio.omnilens.engine

fun pause(thermal: Int) = thermal >= 3

// Preview sampling interval in milliseconds, independent of capture rate.
fun delay(thermal: Int, reference: Boolean) = when {
    pause(thermal) -> 1000
    thermal == 2 -> 250
    !reference || thermal < 0 -> 200
    thermal == 1 -> 100
    else -> 66
}
