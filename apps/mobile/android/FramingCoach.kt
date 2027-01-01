package studio.omnilens.engine

object FramingRules {
    @JvmStatic fun offlineEnglish(locale: java.util.Locale?, network: Boolean, missingData: Boolean) =
        !network && !missingData && locale != null && "en".equals(locale.language)

    private class Edges {
        var count = 0
        var x = 0.0
        var y = 0.0
        var xx = 0.0
        var yy = 0.0
        fun add(u: Double, v: Double) {
            count++
            x += u
            y += v
            xx += u*u
            yy += v*v
        }
        fun spreadX() = xx/count - (x/count)*(x/count)
        fun spreadY() = yy/count - (y/count)*(y/count)
    }

    @JvmStatic fun cue(reference: IntArray, live: IntArray, width: Int): String {
        if (width <= 0 || reference.size != live.size || live.size % width != 0)
            throw IllegalArgumentException("Mismatched edge maps")
        val ref = Edges()
        val frame = Edges()
        var common = 0
        for (i in live.indices) {
            val u = (i % width).toDouble()
            val v = (i / width).toDouble()
            if (reference[i] != 0) ref.add(u, v)
            if (live[i] != 0) {
                frame.add(u, v)
                if (reference[i] != 0) common++
            }
        }
        if (minOf(ref.count, frame.count) < 64) return ""
        if (common >= .95*(ref.count + frame.count - common)) return "Hold steady"
        val dx = (frame.x/frame.count - ref.x/ref.count)/width
        val dy = (frame.y/frame.count - ref.y/ref.count)/(live.size/width)
        if (maxOf(Math.abs(dx), Math.abs(dy)) < .06) {
            val rx = ref.spreadX()
            val ry = ref.spreadY()
            val lx = frame.spreadX()
            val ly = frame.spreadY()
            if (minOf(minOf(rx, ry), minOf(lx, ly)) > 1) {
                if (lx < .64*rx && ly < .64*ry) return "Move closer"
                if (lx > 1.5625*rx && ly > 1.5625*ry) return "Move back"
            }
            return "Align outlines"
        }
        if (Math.abs(dx) > Math.abs(dy)) return if (dx > 0) "Pan right" else "Pan left"
        return if (dy > 0) "Tilt down" else "Tilt up"
    }
}

class FramingCoach {
    private var previous = ""
    private var spoken = ""
    private var since = 0L
    private var lastSpeech = -10000L
    fun reset() {
        previous = ""
        spoken = ""
        lastSpeech = -10000
    }
    fun shouldSpeak(cue: String, now: Long): Boolean {
        if (!previous.equals(cue)) {
            previous = cue
            since = now
            return false
        }
        val pause = if (spoken.equals(cue)) 8000 else 2500
        if (cue.isEmpty() || now - since < 400 || now - lastSpeech < pause) return false
        spoken = cue
        lastSpeech = now
        return true
    }
}
