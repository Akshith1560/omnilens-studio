package studio.omnilens.engine

import java.io.IOException
import java.io.InputStream

object PinImageTest {
    @JvmStatic fun main(args: Array<String>) {
        val stalled = object : InputStream() {
            override fun read() = -1
            override fun read(bytes: ByteArray, offset: Int, count: Int) = 0
        }
        try {
            PinImage.read(stalled, 1024) { false }
            error("Stalled reference was accepted")
        } catch (failure: IOException) {
            check(failure.message == "Reference stream stalled")
        }
        check(PinImage.check(" HTTPS://pin.it/a\n").path == "/a")
        val image = "https://i.pinimg.com/path.jpg"
        val tag = "<META property='OG:IMAGE:SECURE_URL' content='$image'>"
        check(PinImage.preview(tag).toString() == image)
        for (target in listOf("//pin.it.evil.example/a", "http://i.pinimg.com/x",
            "https://pin.it@evil.example", "https://pin.it:443/x", "file:///tmp/pin")) {
            try {
                PinImage.check(java.net.URI("https://pin.it/abc").resolve(target).toString())
                error("Invalid redirect accepted")
            } catch (_: IOException) {
                // Redirects are subject to the same allowlist as pasted URLs.
            }
        }
        println("Pinterest import passed stalled stream, HTTPS, metadata and five redirect checks")
    }
}
