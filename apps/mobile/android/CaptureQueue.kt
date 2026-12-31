package studio.omnilens.engine

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

object CaptureQueue {
    fun interface Sink {
        @Throws(IOException::class)
        fun publish(source: File): String?
    }

    // A matching filename alone cannot establish a successful prior save.
    @JvmStatic @Throws(IOException::class)
    fun identical(source: File, candidate: InputStream?): Boolean {
        if (candidate == null) throw IOException("Cannot verify existing photo")
        candidate.buffered().use { actual ->
            source.inputStream().buffered().use { expected ->
                val block = ByteArray(32768)
                val other = ByteArray(block.size)
                while (true) {
                    val count = expected.read(block)
                    if (count == -1) break
                    var offset = 0
                    while (offset < count) {
                        val n = actual.read(other, offset, count - offset)
                        if (n <= 0) return false
                        offset += n
                    }
                    for (i in 0 until count) if (block[i] != other[i]) return false
                }
                return actual.read() == -1
            }
        }
    }

    // Serialize recovery and new writes across activity recreations.
    @JvmStatic @Synchronized @Throws(IOException::class)
    fun save(folder: File, jpeg: ByteArray?, sink: Sink): String? {
        Files.createDirectories(folder.toPath())
        folder.listFiles { _, name -> name.endsWith(".part") }
            ?.forEach { Files.deleteIfExists(it.toPath()) }

        val ready = if (jpeg == null) {
            folder.listFiles { _, name -> name.startsWith("OmniLens_") && name.endsWith(".jpg") }
                ?.minOrNull() ?: return null
        } else {
            if (jpeg.isEmpty()) throw IOException("Empty capture")
            val id = "OmniLens_${System.currentTimeMillis()}_${UUID.randomUUID()}"
            val temp = File(folder, "$id.part")
            val photo = File(folder, "$id.jpg")
            temp.outputStream().use {
                it.write(jpeg)
                it.fd.sync()
            }
            Files.move(temp.toPath(), photo.toPath(), StandardCopyOption.ATOMIC_MOVE)
            photo
        }

        val location = sink.publish(ready)
        if (location.isNullOrEmpty()) throw IOException("Missing destination")
        Files.delete(ready.toPath())
        return location
    }
}
