package studio.omnilens.engine

import java.io.IOException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CancellationException
import java.util.concurrent.FutureTask
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.function.BooleanSupplier

/** Submission and cancellation belong to the camera UI thread. Providers may ignore interrupts. */
class ReferenceImports {
    private val workers = ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS, ArrayBlockingQueue<Runnable>(1))
    private var current: FutureTask<Void>? = null
    private val decoding = AtomicInteger()
    init { workers.allowCoreThreadTimeOut(true) }

    fun interface Decoder<T> {
        @Throws(IOException::class) fun run(edge: Int): T
    }

    @Throws(IOException::class)
    fun <T> decode(cancelled: BooleanSupplier, decoder: Decoder<T>): T {
        val edge = if (decoding.incrementAndGet() == 1) 1024 else 768
        try {
            if (cancelled.asBoolean) throw CancellationException()
            return try {
                decoder.run(edge)
            } catch (_: OutOfMemoryError) {
                if (cancelled.asBoolean) throw CancellationException()
                decoder.run(edge / 2)
            }
        } finally {
            decoding.decrementAndGet()
        }
    }

    fun cancel() {
        val task = current ?: return
        task.cancel(true)
        workers.remove(task)
        current = null
    }
    fun replace(task: Runnable) {
        cancel()
        val next = FutureTask<Void>(task, null)
        current = next
        workers.execute(next)
    }
    fun close() {
        cancel()
        workers.shutdownNow()
    }
}
