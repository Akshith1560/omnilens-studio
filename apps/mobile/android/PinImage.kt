package studio.omnilens.engine

import java.io.*
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.function.BooleanSupplier
import java.util.regex.Pattern
import javax.net.ssl.HttpsURLConnection

/** Only public Pinterest links and the Pinterest image CDN are accepted, including redirects. */
object PinImage {
    private val spaces = Pattern.compile("^[\\x00-\\x20]+|[\\x00-\\x20]+$")
    private val https = Pattern.compile("https", Pattern.CASE_INSENSITIVE)
    private val hosts = Pattern.compile("pin\\.it|(?:[a-zA-Z0-9-]+\\.)*pinterest\\.com|i\\.pinimg\\.com")
    private val links = Pattern.compile("(?i)(?:^|[\\s(<])(https?://[^\\s>]+)")
    private val punctuation = Pattern.compile("[.,!;)]++$")
    private val tags = Pattern.compile("(?is)<meta\\s+[^>]{1,4096}>")
    private val key = Pattern.compile("""(?i)\s(?:property|name)\s*=\s*["']((og):image(?::secure_url|:url)?|twitter:image(?::src)?)["']""")
    private val content = Pattern.compile("""(?i)\scontent\s*=\s*["']([^"']+)["']""")
    private val amp = Pattern.compile("&amp;")

    @JvmStatic @Throws(IOException::class)
    fun check(text: String): URI {
        val uri = try {
            URI.create(spaces.matcher(text).replaceAll(""))
        } catch (invalid: IllegalArgumentException) {
            throw IOException("Invalid link", invalid)
        }
        val host = uri.host ?: throw IOException("Unsupported link")
        if (!https.matcher(uri.scheme ?: "").matches() ||
            uri.userInfo != null || uri.port != -1 || !hosts.matcher(host).matches())
            throw IOException("Unsupported link")
        return uri
    }

    @JvmStatic @Throws(IOException::class)
    fun sharedLink(text: String): URI {
        if (text.length > 16384) throw IOException("Share message too long")
        val match = links.matcher(text)
        if (!match.find()) throw IOException("Missing Pin link")
        val link = punctuation.matcher(match.group(1) ?: throw IOException("Missing Pin link")).replaceFirst("")
        if (match.find()) throw IOException("Paste one link")
        return check(link)
    }

    @JvmStatic @Throws(IOException::class)
    fun preview(html: String): URI {
        var fallback: URI? = null
        val meta = tags.matcher(html)
        while (meta.find()) {
            val tag = meta.group()
            val type = key.matcher(tag)
            val value = content.matcher(tag)
            if (!type.find() || !value.find()) continue
            val image = try {
                check(amp.matcher(value.group(1) ?: continue).replaceAll("&"))
            } catch (_: IOException) {
                continue
            }
            if (!"i.pinimg.com".equals(image.host)) continue
            if (type.group(2) != null) return image
            if (fallback == null) fallback = image
        }
        return fallback ?: throw IOException("No public preview")
    }

    @JvmStatic @Throws(IOException::class)
    fun read(input: InputStream, limit: Int, cancelled: BooleanSupplier): ByteArray {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(16384)
        while (!cancelled.asBoolean) {
            val n = input.read(buffer)
            if (n < 0) return bytes.toByteArray()
            if (n == 0) throw IOException("Reference stream stalled")
            if (n > limit - bytes.size()) throw IOException("Reference too large")
            bytes.write(buffer, 0, n)
        }
        throw InterruptedIOException("Import cancelled")
    }

    @JvmStatic @Throws(IOException::class)
    fun fetch(text: String, cancelled: BooleanSupplier): ByteArray {
        var uri = sharedLink(text)
        for (hop in 0 until 7) {
            if (cancelled.asBoolean) throw InterruptedIOException()
            val connection = uri.toURL().openConnection()
            if (connection !is HttpsURLConnection) throw IOException("Unsupported link")
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 5000
                connection.readTimeout = 8000
                val status = connection.responseCode
                if (status in 300..399) {
                    val location = connection.getHeaderField("Location") ?: throw IOException("Missing redirect")
                    uri = check(uri.resolve(location).toString())
                    continue
                }
                if (status != 200) throw IOException("Preview unavailable")
                val image = "i.pinimg.com".equals(uri.host)
                val input = connection.inputStream
                val bytes = try {
                    read(input, if (image) 8388608 else 2097152, cancelled)
                } finally {
                    input.close()
                }
                if (cancelled.asBoolean) throw InterruptedIOException()
                if (image) return bytes
                uri = preview(String(bytes, StandardCharsets.UTF_8))
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("Too many redirects")
    }
}
