package studio.omnilens.engine

import android.graphics.Bitmap

fun main() {
    fun verify(w: Int, h: Int, expectedWidth: Int, expectedHeight: Int) {
        val profile = LookSample.extract(Bitmap(w, h, -1)) ?: throw AssertionError()
        if (Bitmap.scaledWidth != expectedWidth || Bitmap.scaledHeight != expectedHeight ||
            Math.abs(profile[0] - 100) > 0.001) throw AssertionError()
    }
    verify(4096, 2048, 160, 80)
    verify(2048, 4096, 80, 160)
    verify(4096, 1, 160, 1)
    verify(1, 4096, 1, 160)
    verify(17, 9, 17, 9)
    if (LookSample.extract(Bitmap(1, 1, 0)) != null) throw AssertionError()
    Bitmap.fail = true
    try {
        LookSample.extract(Bitmap(1, 1, -1))
        throw AssertionError()
    } catch (_: IllegalStateException) {
        println("Reference sampling passed: 5 dimensions, white profile, transparent input and scaling failure")
    }
}
