package studio.omnilens.engine

/** UI-thread state. A new selection invalidates even a reply for the same photo. */
class ReferenceMask<T> {
    private var generation = 0L
    private var mask: T? = null
    private var pending = false
    private var style = 0
    private var ink = 0

    fun retarget(nextStyle: Int, nextInk: Int): Boolean {
        if (nextStyle != 2 && nextStyle != 4) return false
        style = nextStyle
        ink = nextInk
        return pending
    }

    fun style() = style
    fun ink() = ink
    fun get(): T? = mask
    fun start(): Long {
        pending = true
        return ++generation
    }
    fun cancel() {
        pending = false
        generation++
    }
    fun reset() {
        cancel()
        mask = null
    }
    fun accept(request: Long, result: T?): Boolean {
        if (request != generation || !pending) return false
        pending = false
        mask = result ?: return false
        return true
    }
}
