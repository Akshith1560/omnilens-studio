package studio.omnilens.engine

private const val DETAIL = "Need clearer outlines"
private const val SENSOR = "Waiting for angle sensor"
private const val ANGLE = "Match the pinned angle"

object ShutterRules {
    const val HOLD_MS = 600
    const val MAX_GAP_MS = 350
    @JvmStatic fun guidance(cue: String, pinned: Boolean, aligned: Boolean, now: Long, sample: Long) = when {
        cue.isEmpty() -> DETAIL
        pinned && !fresh(now, sample) -> SENSOR
        pinned && !aligned -> ANGLE
        else -> cue
    }
    @JvmStatic fun fresh(now: Long, sample: Long) = sample > 0 && now >= sample && now - sample <= MAX_GAP_MS
    @JvmStatic fun percent(intersection: Int, union: Int) =
        if (union <= 0) 0 else (100L * intersection / union).toInt()
}

/** One explicit arming permits at most one capture. Only confirmed frames advance the hold. */
class AutoShutter {
    private var waiting = "Match 95%"
    private var first = -1L
    private var last = -1L
    private var enabled = false
    private var generation = 0L
    fun holdLabel() = when {
        !enabled -> ""
        first < 0 -> "Auto shot • $waiting"
        else -> "Hold steady • ${100*(last-first)/ShutterRules.HOLD_MS}%"
    }
    fun armed() = enabled
    fun frameToken() = generation
    fun current(token: Long) = token == generation
    fun arm(value: Boolean) {
        generation++
        enabled = value
        reset()
    }
    fun reset() {
        first = -1
        last = -1
        waiting = "Match 95%"
    }
    fun angleBlocked(stale: Boolean) {
        reset()
        waiting = if (stale) SENSOR else ANGLE
    }
    fun updateFrame(now: Long, intersection: Int, union: Int, pinned: Boolean, aligned: Boolean,
                    sample: Long, cue: String): Boolean {
        if (cue.isEmpty()) {
            reset()
            waiting = DETAIL
            return false
        }
        return update(now, intersection, union, pinned, aligned, sample)
    }
    fun acceptFrame(requested: Long, delivered: Long): Boolean {
        if (ShutterRules.fresh(delivered, requested)) return true
        reset()
        return false
    }
    fun update(now: Long, intersection: Int, union: Int) =
        update(now, intersection, union, false, false, 0)

    fun update(now: Long, intersection: Int, union: Int, pinned: Boolean, aligned: Boolean, sample: Long): Boolean {
        if (pinned && (!aligned || !ShutterRules.fresh(now, sample))) {
            angleBlocked(!ShutterRules.fresh(now, sample))
            return false
        }
        if (!enabled || union < 64 || intersection > union || 100L*intersection < 95L*union) {
            reset()
            return false
        }
        if (first < 0 || now < last || now-last > ShutterRules.MAX_GAP_MS) first = now
        last = now
        if (now-first < ShutterRules.HOLD_MS) return false
        arm(false)
        return true
    }
}
