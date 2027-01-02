package studio.omnilens.engine

import java.io.*
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.util.UUID
import studio.omnilens.engine.ExportCheck.Result

object ExportQueue {
    @JvmField val extensions = arrayOf("png", "jpg", "webp", "lossless.webp")
    @JvmField val labels = arrayOf("PNG", "JPEG", "WebP lossy", "WebP lossless")
    private val staged = Regex("edit-[0-9]+-[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}[.](png|jpg|webp|lossless[.]webp)")
    fun interface Destination { @Throws(IOException::class) fun open(): OutputStream? }

    @JvmStatic fun caption(edited: Boolean, viewingOriginal: Boolean) = when {
        !edited -> "Export copy"
        viewingOriginal -> "Export edits • original shown for comparison"
        else -> "Export edits"
    }

    @JvmStatic fun count(sdk: Int) = if (sdk >= 30) 4 else 3

    @JvmStatic fun options(sdk: Int, preview: String, original: String?): Array<String> {
        val count = count(sdk)
        return Array(if (original == null) count else count * 2) { i ->
            val format = i % count
            val size = if (i < count) preview else "source size $original"
            labels[format] + " • " + size + if (format == 1) " • white background" else ""
        }
    }

    @JvmStatic fun previewSample(width: Int, height: Int): Int {
        if (width <= 0 || height <= 0) return 0
        val edge = maxOf(width, height)
        var sample = 1
        while (edge > 320L * sample) sample *= 2
        return sample
    }

    @JvmStatic fun format(file: File) = extensions.indexOfLast { file.name.endsWith(".$it") }

    @JvmStatic fun restore(dir: File, name: String?): File? =
        if (name != null && staged.matches(name)) File(dir, name) else null

    @JvmStatic @Synchronized @Throws(IOException::class)
    fun pending(dir: File): Array<File> {
        Files.createDirectories(dir.toPath())
        val files = dir.listFiles() ?: throw IOException("Cannot list exports")
        val ready = ArrayList<File>()
        for (file in files) {
            if (!file.name.startsWith("edit-") || !Files.isRegularFile(file.toPath(), NOFOLLOW_LINKS)) continue
            if (file.name.endsWith(".part")) file.delete()
            else if (format(file) >= 0 && file.length() > 0) ready.add(file)
        }
        return ready.sorted().toTypedArray()
    }

    @JvmStatic @Synchronized @Throws(IOException::class)
    fun stage(dir: File, format: Int, encoder: ExportCheck.Encoder): File {
        Files.createDirectories(dir.toPath())
        val name = "edit-" + System.currentTimeMillis() + "-" + UUID.randomUUID()
        val part = File(dir, "$name.part")
        val ready = File(dir, name + "." + extensions[format])
        try {
            part.outputStream().use {
                if (!encoder.encode(it)) throw IOException("Encoding failed")
                it.fd.sync()
            }
            if (part.length() == 0L) throw IOException("Empty export")
            Files.move(part.toPath(), ready.toPath(), ATOMIC_MOVE)
            return ready
        } finally {
            part.delete()
        }
    }

    @JvmStatic @Synchronized @Throws(IOException::class)
    fun deliver(file: File, dest: Destination, reader: ExportCheck.Reader): Result {
        if (!Files.isRegularFile(file.toPath(), NOFOLLOW_LINKS)) throw IOException("No pending export")
        val result = ExportCheck.save(dest.open(), { Files.copy(file.toPath(), it) > 0 }, reader)
        if (result == Result.VERIFIED) Files.delete(file.toPath())
        return result
    }

    @JvmStatic @Synchronized @Throws(IOException::class)
    fun reconcile(file: File, reader: ExportCheck.Reader): Result {
        if (!Files.isRegularFile(file.toPath(), NOFOLLOW_LINKS) || file.length() == 0L)
            throw IOException("No pending export")
        val result = try {
            file.inputStream().use { local ->
                reader.open()?.use { ExportCheck.compare(local, it) } ?: Result.UNREADABLE
            }
        } catch (_: IOException) {
            Result.UNREADABLE
        } catch (_: RuntimeException) {
            Result.UNREADABLE
        }
        // The staged copy must survive even a close failure on either stream.
        if (result == Result.VERIFIED) Files.delete(file.toPath())
        return result
    }

    @JvmStatic @Synchronized fun cancelNew(file: File?, request: Int) =
        file != null && request in 10 until 10 + extensions.size && format(file) == request - 10 && file.delete()

    @JvmStatic @Synchronized fun discard(file: File) = file.delete()
}
