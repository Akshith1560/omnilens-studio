package studio.omnilens.engine

/** Positive IDs follow Camera2 CONTROL_AWB_MODE. Zero restores template defaults. */
object WhiteBalance {
    const val DEFAULT = 0
    const val LOCK = -1
    const val AUTO = 1
    private val names = arrayOf("Automatic", "Automatic", "Incandescent", "Fluorescent",
        "Warm fluorescent", "Daylight", "Cloudy daylight", "Twilight", "Shade")

    @JvmStatic fun label(choice: Int) =
        if (choice == LOCK) "Lock auto white balance" else names[choice]

    @JvmStatic fun options(modes: IntArray?, lockAvailable: Boolean): java.util.ArrayList<Int> {
        val result = java.util.ArrayList<Int>()
        result.add(DEFAULT)
        if (modes != null) for (mode in modes) {
            if (mode == AUTO && lockAvailable && !result.contains(LOCK)) result.add(LOCK)
            if (mode > AUTO && mode < names.size && !result.contains(mode)) result.add(mode)
        }
        return result
    }

    @JvmStatic fun mode(choice: Int) = if (choice == LOCK) AUTO else choice
}
