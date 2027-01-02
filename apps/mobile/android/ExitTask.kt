package studio.omnilens.engine

/** Decode only known task labels and numeric build codes from Android summaries. */
enum class ExitTask(@JvmField val label: String) {
    BENCHMARK("4K test"), PORTRAIT("Portrait segmentation"), PHOTO("Open photo"),
    CAMERA("Open camera capture"), COLOR("Open color reference"), EXPORT("Export image");

    fun summary() = "omnilens-v1/$name".toByteArray(Charsets.US_ASCII)
    fun summary(build: Long) = if (build <= 0) summary()
        else "omnilens-v2/$build/$name".toByteArray(Charsets.US_ASCII)

    companion object {
        @JvmStatic fun report(build: Long, api: Int, history: String, last: String?): String {
            val installed = if (build > 0) " • Installed build $build" else ""
            val attempt = last?.let { "\n\nLast 4K attempt\n$it" }.orEmpty()
            return "OmniLens Studio • Android API $api$installed\n\nRecent app exits\n$history$attempt"
        }

        @JvmStatic fun memory(pssKiB: Long): String {
            if (pssKiB <= 0) return ""
            val amount = if (pssKiB < 1024) "<1" else (pssKiB / 1024).toString()
            return " • Last PSS $amount MiB"
        }

        @JvmStatic fun describe(summary: ByteArray?): String {
            if (summary == null || summary.size > 128) return ""
            val fields = String(summary, Charsets.US_ASCII).split('/')
            if (fields.size == 2 && fields[0] == "omnilens-v1")
                return entries.find { it.name == fields[1] }?.label.orEmpty()
            if (fields.size != 3 || fields[0] != "omnilens-v2" ||
                !fields[1].matches(Regex("[1-9][0-9]{0,18}"))) return ""
            val build = fields[1].toLongOrNull() ?: return ""
            val task = entries.find { it.name == fields[2] } ?: return ""
            return task.label + " (build $build)"
        }

        @JvmStatic fun editor(request: Int) = when {
            request >= 10 -> EXPORT
            request == 4 -> COLOR
            request == 3 -> CAMERA
            else -> PHOTO
        }
    }
}
