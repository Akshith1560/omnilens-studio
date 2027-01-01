package studio.omnilens.engine

/** Deterministic sample for checking migrations against the 0.82 pipeline. */
object ColorParity {
    @JvmStatic fun main(args: Array<String>) {
        val random = java.util.Random(83L)
        val source = IntArray(65536) { random.nextInt() }
        val target = IntArray(65536) { random.nextInt() or 0xff000000.toInt() }
        val from = requireNotNull(ReferenceProfile.profile(source))
        val to = requireNotNull(ReferenceProfile.profile(target))
        val look = ReferenceLook(from, to)
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val bytes = java.nio.ByteBuffer.allocate(source.size * 4)
        for (value in from + to) bytes.putDouble(value)
        digest.update(bytes.array(), 0, bytes.position())
        for (index in Filters.names.indices) for (strength in intArrayOf(0, 1, 25, 50, 99, 100)) {
            val pixels = source.clone()
            Filters.apply(pixels, index, strength)
            look.apply(pixels, 100 - strength)
            bytes.clear()
            bytes.asIntBuffer().put(pixels)
            digest.update(bytes.array())
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        check(actual == "dc229d746c13c3749f47443abcc011dfcbcd2b794d8a0c29c01e305c1e81df15") { "Mismatch with 0.82 color pipeline: $actual" }
        println("Color sample: $actual")
    }
}
