package studio.omnilens.engine

import java.util.Random

object ReferenceLookTest {
    @JvmStatic fun main(args: Array<String>) {
        val colors = Random(21).ints(65536).map { it or 0xff000000.toInt() }.toArray()
        val profile = checkNotNull(ReferenceProfile.profile(colors))
        check(ReferenceProfile.profile(intArrayOf(0x00ffffff)) == null)
        fun solid(argb: Int) = checkNotNull(ReferenceProfile.profile(intArrayOf(argb)))
        val white = solid(-1)
        check(Math.abs(white[0] - 100) < .001 && Math.abs(white[1]) < .001 && Math.abs(white[2]) < .001)
        val result = colors.clone()
        ReferenceLook(profile, profile).apply(result, 100)
        check(result.contentEquals(colors))
        val neutral = solid(0xff808080.toInt())
        val warm = solid(0xffc08040.toInt())
        val cube = ReferenceLook(neutral, warm)
        val gray = intArrayOf(0x99808080.toInt(), 0xff808080.toInt())
        cube.apply(gray, 0)
        check(gray[0] == 0x99808080.toInt())
        cube.apply(gray, 50)
        check(gray[0] == 0x99a08060.toInt())
        gray[1] = 0xff808080.toInt()
        cube.apply(gray, 100)
        check(gray[1] == 0xffc08040.toInt())
        check(gray[0] ushr 24 == 0x99)
        val ramp = IntArray(256) { 0xff000000.toInt() or (it * 0x010101) }
        ReferenceLook(neutral, white).apply(ramp, 100)
        check(ramp[255] == -1)
        for (i in 1..255) check((ramp[i] and 255) >= (ramp[i - 1] and 255))
        println("Color matching passed: 65,536 identity samples, D65, strength, target color, alpha and 256 ramp values")
    }
}
