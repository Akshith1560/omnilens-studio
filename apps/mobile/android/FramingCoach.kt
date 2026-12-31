package studio.omnilens.engine

import kotlin.math.abs

class FramingCoach {
    private var previous = ""
    private var spoken = ""
    private var since = 0L
    private var lastSpeech = -10000L

    fun reset() {
        previous = ""
        spoken = ""
        lastSpeech = -10000L
    }

    fun shouldSpeak(cue: String, now: Long): Boolean {
        if (previous != cue) {
            previous = cue
            since = now
            return false
        }
        val cooldown = if (spoken == cue) 8000 else 2500
        if (cue.isEmpty() || now - since < 400 || now - lastSpeech < cooldown) return false
        spoken = cue
        lastSpeech = now
        return true
    }

    companion object {
        @JvmStatic fun cue(reference: IntArray, live: IntArray, width: Int): String {
            require(width > 0 && reference.size == live.size && live.size % width == 0) {
                "Mismatched edge maps"
            }
            var n = 0
            var m = 0
            var common = 0
            var rx = 0.0
            var ry = 0.0
            var x = 0.0
            var y = 0.0
            for (i in live.indices) {
                if (reference[i] != 0) {
                    n++
                    rx += i % width
                    ry += i / width
                }
                if (live[i] != 0) {
                    m++
                    x += i % width
                    y += i / width
                    if (reference[i] != 0) common++
                }
            }
            if (minOf(n, m) < 64) return ""
            if (common >= 0.95 * (n + m - common)) return "Hold steady"
            val dx = (x / m - rx / n) / width
            val dy = (y / m - ry / n) / (live.size / width)
            if (maxOf(abs(dx), abs(dy)) < 0.06) return "Align outlines"
            if (abs(dx) > abs(dy)) return if (dx > 0) "Pan right" else "Pan left"
            return if (dy > 0) "Tilt down" else "Tilt up"
        }
    }
}
