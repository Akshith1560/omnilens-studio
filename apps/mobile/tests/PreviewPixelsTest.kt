package studio.omnilens.engine

import java.io.IOException
import java.util.Random

object PreviewPixelsTest {
    @JvmStatic fun main(args: Array<String>) {
        val queue = Filters.PreviewQueue()
        check(queue.request(100))
        for (i in 99 downTo 0) check(!queue.request(i))
        check(!queue.finish(100) && queue.latest() == 0)
        check(queue.request(queue.latest()) && queue.finish(0))
        check(queue.request(45) && !queue.request(50) && !queue.request(45) && queue.finish(45))
        check(queue.request(0) && !queue.request(45))
        check(!queue.finish(0) && queue.latest() == 45)
        check(queue.request(queue.latest()) && queue.finish(45))
        check(queue.request(80) && !queue.cancelled())
        queue.close()
        check(queue.cancelled() && !queue.finish(80) && !queue.request(90))
        println("Filter queue passed: 100 rapid changes, return to same strength, comparison restore and dismissal")

        for (constrained in listOf(false, true)) for (reference in listOf(false, true)) {
            val max = if (reference) 320 else if (constrained) 800 else 1600
            val calls = mutableListOf<Int>()
            val edge = PreviewPixels.open(reference, constrained) { n ->
                calls.add(n)
                if (n == max) throw OutOfMemoryError()
                n
            }
            check(edge == max / 2 && calls == listOf(max, max / 2))
            calls.clear()
            val oom = runCatching {
                PreviewPixels.open<Int>(reference, constrained) { calls.add(it); throw OutOfMemoryError() }
            }.exceptionOrNull()
            check(oom is OutOfMemoryError && calls.size == 2)
            calls.clear()
            val io = runCatching {
                PreviewPixels.open<Int>(reference, constrained) { calls.add(it); throw IOException() }
            }.exceptionOrNull()
            check(io is IOException && calls.size == 1)
        }
        println("Decode retry passed for photos and references under normal and constrained memory")
        check(PreviewPixels.divider(-10f, 100f, 500f) == 100f)
        check(PreviewPixels.divider(320.5f, 100f, 500f) == 320.5f)
        check(PreviewPixels.divider(800f, 100f, 500f) == 500f)
        val image = Random(42).ints(1600 * 1600).toArray()
        val copy = image.clone()
        PreviewPixels.edit(copy, 1600, 0f, 1f, 0f, 0f)
        check(copy.contentEquals(image))
        PreviewPixels.edit(copy, 1600, 3f, 0f, 0f, 1f)
        for (i in copy.indices) {
            val p = copy[i]
            check((p ushr 24) == (image[i] ushr 24))
            check((p and 255) == ((p shr 8) and 255) && (p and 255) == ((p shr 16) and 255))
        }
        val colors = intArrayOf(0xffff00ff.toInt(), 0xffffff00.toInt(), -1, 0xff000000.toInt())
        PreviewPixels.edit(colors, 2, 0f, 1f, 1f, 0f)
        check(colors.contentEquals(intArrayOf(0xff9900ff.toInt(), 0xffffcc00.toInt(), -1, 0xff000000.toInt())))
        val edge = IntArray(9)
        edge[4] = 0xff606060.toInt()
        PreviewPixels.edit(edge, 3, 0f, 1f, 0f, 1f)
        check(edge[4] == 0xffc0c0c0.toInt())
        println("Preview passed: 1600 square identity, grayscale, alpha, film and detail")
    }
}
