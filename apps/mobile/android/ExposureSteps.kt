package studio.omnilens.engine

object Shutter {
    const val SECOND = 1_000_000_000L
    const val PREVIEW_LIMIT = SECOND / 15

    @JvmStatic fun label(time: Long) =
        if (time >= SECOND) "${time / SECOND} s" else "1/${Math.round(SECOND.toDouble() / time)} s"

    @JvmStatic fun duration(time: Long, still: Boolean) =
        if (still) time else minOf(time, PREVIEW_LIMIT)
}

class ExposureSteps(low: Int, high: Int, shortest: Long, longest: Long, frameLimit: Long) {
    @JvmField val iso = java.util.ArrayList<Int>()
    @JvmField val times = java.util.ArrayList<Long>()

    init {
        if (low > 0 && high >= low && shortest > 0 && shortest <= Shutter.PREVIEW_LIMIT) {
            iso.add(low)
            for (value in intArrayOf(25,50,64,80,100,125,160,200,250,320,400,500,640,800,
                1000,1250,1600,2000,2500,3200,4000,5000,6400,8000,10000,12800,16000,25600,51200)) {
                if (value > low && value < high) iso.add(value)
            }
            if (high > low) iso.add(high)
            val end = minOf(longest, frameLimit)
            for (divisor in intArrayOf(8000,6400,5000,4000,3200,2500,2000,1600,1250,1000,
                800,640,500,400,320,250,200,160,125,100,80,60,50,48,40,30,25,20,15,10,8,6,5,4,3,2)) {
                val nanos = Shutter.SECOND / divisor
                if (nanos in shortest..end) times.add(nanos)
            }
            for (seconds in intArrayOf(1,2,3,4,5,6,8,10,15,20,25,30)) {
                val nanos = seconds * Shutter.SECOND
                if (nanos in shortest..end) times.add(nanos)
            }
        }
    }
}
