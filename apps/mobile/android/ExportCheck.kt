package studio.omnilens.engine

import java.io.*
import java.security.DigestOutputStream
import java.security.MessageDigest

object ExportCheck {
    enum class Result { VERIFIED, DIFFERENT, UNREADABLE }
    fun interface Encoder { @Throws(IOException::class) fun encode(out: OutputStream): Boolean }
    fun interface Reader { @Throws(IOException::class) fun open(): InputStream? }

    /** Hash the encoder output and reopen the destination without retaining a second image. */
    @JvmStatic @Throws(IOException::class)
    fun save(destination: OutputStream?, encoder: Encoder, reader: Reader): Result {
        if (destination == null) throw IOException("Missing destination")
        val digest = MessageDigest.getInstance("SHA-256")
        DigestOutputStream(destination, digest).use { out ->
            if (!encoder.encode(out)) throw IOException("Encoding failed")
            out.flush()
        }
        val expected = digest.digest()
        if (MessageDigest.isEqual(expected, digest.digest())) throw IOException("Empty export")
        return try {
            val input = reader.open() ?: return Result.UNREADABLE
            input.use {
                val bytes = ByteArray(32768)
                while (true) {
                    val n = it.read(bytes)
                    if (n < 0) break
                    if (n == 0) return Result.UNREADABLE
                    digest.update(bytes, 0, n)
                }
                if (MessageDigest.isEqual(expected, digest.digest())) Result.VERIFIED else Result.DIFFERENT
            }
        } catch (_: IOException) {
            Result.UNREADABLE
        } catch (_: RuntimeException) {
            Result.UNREADABLE
        }
    }

    /** SAF providers can return partial reads even when the bytes are identical. */
    internal fun compare(local: InputStream, saved: InputStream): Result {
        val a = ByteArray(32768)
        val b = ByteArray(a.size)
        while (true) {
            val length = local.read(a)
            if (length < 0) break
            if (length == 0) return Result.UNREADABLE
            var offset = 0
            while (offset < length) {
                val count = saved.read(b, offset, length - offset)
                if (count < 0) return Result.DIFFERENT
                if (count == 0) return Result.UNREADABLE
                offset += count
            }
            for (i in 0 until length) if (a[i] != b[i]) return Result.DIFFERENT
        }
        return if (saved.read() == -1) Result.VERIFIED else Result.DIFFERENT
    }
}
