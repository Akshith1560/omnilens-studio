package studio.omnilens.engine

import java.io.*
import java.util.Random
import studio.omnilens.engine.ExportCheck.Result

object ExportCheckTest {
    @JvmStatic fun main(args: Array<String>) {
        val data = ByteArray(98315).also { Random(32).nextBytes(it) }
        val encode = ExportCheck.Encoder { out ->
            out.write(data[0].toInt() and 255)
            out.write(data, 1, data.size - 1)
            true
        }
        var closed = false
        val file = object : ByteArrayOutputStream() {
            override fun close() { closed = true }
        }
        val result = ExportCheck.save(file, encode) {
            check(closed)
            object : ByteArrayInputStream(file.toByteArray()) {
                override fun read(b: ByteArray, p: Int, n: Int) = super.read(b, p, minOf(n, 73))
            }
        }
        check(result == Result.VERIFIED)
        for (delta in -1..1) {
            val copy = data.copyOf(data.size + delta)
            if (delta == 0) copy[32768] = (copy[32768].toInt() xor 1).toByte()
            check(ExportCheck.save(ByteArrayOutputStream(), encode) { copy.inputStream() } == Result.DIFFERENT)
        }
        check(ExportCheck.save(ByteArrayOutputStream(), encode) { null } == Result.UNREADABLE)
        check(ExportCheck.save(ByteArrayOutputStream(), encode) { throw SecurityException() } == Result.UNREADABLE)
        for (mode in 0..3) {
            val destination = if (mode == 0) null else object : ByteArrayOutputStream() {
                override fun close() { if (mode == 3) throw IOException() }
            }
            val error = runCatching {
                ExportCheck.save(destination, {
                    if (mode == 3) it.write(42)
                    mode != 1
                }) { error("Reader opened after failed export") }
            }.exceptionOrNull()
            check(error is IOException)
        }
        println("Export verification passed: fragmented, altered, short, extended, unavailable, empty, encoding and close failures")
    }
}
