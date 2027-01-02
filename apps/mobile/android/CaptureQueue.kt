package studio.omnilens.engine

import java.io.*
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.util.UUID

object CaptureQueue {
    fun interface ReadBack { @Throws(IOException::class) fun open(): InputStream? }
    fun interface Sink { @Throws(IOException::class) fun publish(source: File): String? }

    @JvmStatic @Throws(IOException::class)
    fun identical(source: File, candidate: InputStream?): Boolean {
        if (candidate == null) throw IOException("Cannot verify existing photo")
        return BufferedInputStream(candidate).use { saved ->
            source.inputStream().buffered().use { local ->
                ExportCheck.compare(local, saved) == ExportCheck.Result.VERIFIED
            }
        }
    }

    @JvmStatic @Throws(IOException::class)
    fun copyVerified(source: File, destination: OutputStream?, readBack: ReadBack) {
        if (destination == null) throw IOException("Cannot open photo")
        destination.use {
            Files.copy(source.toPath(), it)
            it.flush()
            if (it is FileOutputStream) it.fd.sync()
        }
        if (!identical(source, readBack.open())) throw IOException("Saved JPEG differs from capture")
    }

    @JvmStatic @Throws(IOException::class)
    fun legacyCopy(source: File, folder: File): File {
        val file = File(folder, source.name)
        if (Files.exists(file.toPath(), NOFOLLOW_LINKS)) {
            if (Files.isRegularFile(file.toPath(), NOFOLLOW_LINKS) && identical(source, file.inputStream()))
                return file
            throw IOException("Existing photo differs from staged capture")
        }
        val temp = File(folder, source.name + ".part")
        copyVerified(source, temp.outputStream()) { temp.inputStream() }
        Files.move(temp.toPath(), file.toPath())
        return file
    }

    @JvmStatic @Synchronized @Throws(IOException::class)
    fun pending(folder: File): Array<File> {
        Files.createDirectories(folder.toPath())
        val files = folder.listFiles { file ->
            file.name.startsWith("OmniLens_") && file.name.endsWith(".jpg") &&
                Files.isRegularFile(file.toPath(), NOFOLLOW_LINKS)
        } ?: throw IOException("Cannot list staged photos")
        files.sort()
        return files
    }

    @JvmStatic @Synchronized @Throws(IOException::class)
    fun recover(folder: File, name: String, sink: Sink): String? {
        val file = pending(folder).find { it.name == name } ?: return null
        return publish(file, sink)
    }

    @JvmStatic @Synchronized @Throws(IOException::class)
    fun save(folder: File, jpeg: ByteArray?, sink: Sink): String? {
        Files.createDirectories(folder.toPath())
        folder.listFiles { _, name -> name.endsWith(".part") }?.forEach { Files.deleteIfExists(it.toPath()) }
        if (jpeg == null) return pending(folder).firstOrNull()?.let { publish(it, sink) }
        if (jpeg.isEmpty()) throw IOException("Empty capture")
        val id = "OmniLens_" + System.currentTimeMillis() + "_" + UUID.randomUUID()
        val temp = File(folder, "$id.part")
        val ready = File(folder, "$id.jpg")
        temp.outputStream().use {
            it.write(jpeg)
            it.fd.sync()
        }
        Files.move(temp.toPath(), ready.toPath(), ATOMIC_MOVE)
        return publish(ready, sink)
    }

    private fun publish(file: File, sink: Sink): String {
        val location = sink.publish(file)
        if (location.isNullOrEmpty()) throw IOException("Missing destination")
        Files.delete(file.toPath())
        return location
    }
}
