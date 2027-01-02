package studio.omnilens.engine

import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger

object ReferenceImportsTest {
    @JvmStatic fun main(args: Array<String>) {
        val imports = ReferenceImports()
        val tries = AtomicInteger()
        val retry = imports.decode({ false }) { edge ->
            if (tries.incrementAndGet() == 1) {
                check(edge == 1024)
                val overlap = imports.decode({ false }) { n ->
                    if (n == 768) throw OutOfMemoryError()
                    n
                }
                check(overlap == 384)
                throw OutOfMemoryError()
            }
            edge
        }
        check(retry == 512 && tries.get() == 2)
        for (cancel in listOf(true, false)) {
            tries.set(0)
            val failure = runCatching {
                imports.decode<Int>({ cancel && tries.get() > 0 }) {
                    tries.incrementAndGet()
                    throw OutOfMemoryError()
                }
            }.exceptionOrNull()
            if (cancel) check(failure is CancellationException && tries.get() == 1)
            else check(failure is OutOfMemoryError && tries.get() == 2)
        }
        check(imports.decode({ false }) { it } == 1024)
        println("Reference decode passed: overlap, half-size retries, cancellation and budget recovery")
        val release = CountDownLatch(1)
        val done = CountDownLatch(1)
        val stale = AtomicInteger()
        try {
            repeat(2) {
                val started = CountDownLatch(1)
                imports.replace {
                    started.countDown()
                    while (true) {
                        try {
                            release.await()
                            break
                        } catch (_: InterruptedException) {
                            // Simulate a provider that ignores cancellation.
                        }
                    }
                }
                check(started.await(3, TimeUnit.SECONDS))
            }
            repeat(100) { imports.replace { stale.incrementAndGet() } }
            imports.cancel()
            imports.replace { done.countDown() }
            check(done.count == 1L)
            release.countDown()
            check(done.await(3, TimeUnit.SECONDS))
            check(stale.get() == 0)
        } finally {
            release.countDown()
            imports.close()
        }
        println("Reference imports passed: two blocked workers, 100 superseded requests, latest delivered")
    }
}
