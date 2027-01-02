package studio.omnilens.engine

object FocusAssistTest {
    @JvmStatic fun main(args: Array<String>) {
        for (limit in floatArrayOf(.25f, 5f, 10.5f, 100f)) {
            var last = 0f
            for (i in 0..100) {
                val current = FocusAssist.distance(limit, i)
                check(current >= last && current <= limit)
                last = current
            }
            check(last == limit)
            check(FocusAssist.distance(limit, -1) == 0f)
            check(FocusAssist.distance(limit, 101) == limit)
        }
        for (bad in floatArrayOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            check(runCatching { FocusAssist.distance(bad, 50) }.exceptionOrNull() is IllegalArgumentException)
        }
        for (k in 1..3) {
            val image = IntArray(96 * 128) { if (it % 96 < 48) 0xff000000.toInt() else -1 }
            val marks = IntArray(image.size)
            marks[96 + 47] = 0xe0ff9922.toInt()
            FocusAssist.mark(image, marks, 96, FocusAssist.COLORS[k])
            check(marks[96 + 47] == 0xe0ff9922.toInt())
            check(marks[96 + 48] == FocusAssist.COLORS[k])
            check(marks.count { it != 0 } == 252)
            FrameWindow(4, 96, 128).mask(marks, 96)
            check(marks.count { it != 0 } == 192)
            marks.fill(0)
            for (i in image.indices) image[i] = 0xff000000.toInt() or ((i % 96) * 0x010101)
            FocusAssist.mark(image, marks, 96, FocusAssist.COLORS[k])
            check(marks.all { it == 0 })
        }
        println("Focus passed: 404 slider positions, invalid limits, three colors, edges, gradient, warnings and mask")
    }
}
