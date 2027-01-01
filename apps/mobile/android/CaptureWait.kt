package studio.omnilens.engine

/** Main-thread ownership until the JPEG is handed to storage. */
class CaptureWait {
    private var sequence = 0L
    private var pending = 0L

    fun begin(): Long {
        if (waiting()) throw IllegalStateException("Still awaiting JPEG")
        pending = ++sequence
        return pending
    }

    fun waiting() = pending != 0L
    fun owns(token: Long) = waiting() && pending == token
    fun finish(): Boolean {
        if (!waiting()) return false
        pending = 0L
        return true
    }

    fun timeoutMs(shutterNanos: Long) = 15000L + maxOf(0L, shutterNanos) / 1000000L
}
