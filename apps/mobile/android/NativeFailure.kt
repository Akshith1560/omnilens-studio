package studio.omnilens.engine;

enum class NativeFailure(@JvmField val message: String) {
    MEMORY("Low memory • close other apps and retry"),
    LIBRARY("Native library unavailable"),
    MODEL("Invalid portrait model or mask • check the app version"),
    SUBJECT("No person detected • try a clearer portrait"),
    START("Processing service unavailable"),
    STOPPED("Processing service stopped"),
    TIMEOUT("No response after 60 seconds"),
    TRANSFER("Could not transfer processing data"),
    PROCESS("Processing failed");

    companion object {
        @JvmStatic fun describe(benchmark: Boolean, code: String?): String {
            val failure = entries.find { it.name == code } ?: PROCESS
            if (!benchmark) return "Portrait • " + failure.message
            val reason = if (failure == SUBJECT || failure == MODEL) PROCESS else failure
            return "4K • " + reason.message
        }

        @JvmStatic fun validTensor(shape: IntArray?, channels: Int) =
            shape != null && shape.size == 4 && shape[0] == 1 && shape[1] == 256 &&
                shape[2] == 256 && shape[3] == channels

        @JvmStatic fun maskAlpha(confidence: Float) =
            if (confidence.isFinite()) Math.round(confidence * 255).coerceIn(0, 255) else -1

        // CPU and GPU float RGBA, packed output and a shared-memory staging buffer.
        const val BENCHMARK_BYTES = 3840L * 2160 * (16 + 16 + 4 + 16)
        @JvmStatic fun benchmarkFits(lowMemory: Boolean, available: Long, threshold: Long) =
            !lowMemory && threshold >= 0 && available >= threshold && available - threshold >= BENCHMARK_BYTES

        @JvmStatic fun attemptSummary(started: Long, result: String?): String? {
            if (started <= 0) return result?.let { "Earlier result • time unknown\n$it" }
            val time = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
                java.text.DateFormat.MEDIUM).format(java.util.Date(started))
            return time + "\n" + (result ?: "No result recorded • check Recent app exits")
        }

        @JvmStatic fun benchmarkResult(ms: Double, failure: String?): String {
            if (failure != null) return describe(true, failure)
            when (ms) {
                -1.0 -> return "4K • GPU initialization failed"
                -2.0 -> return "4K • GPU benchmark setup failed"
                -6.0 -> return "4K • Native engine error"
            }
            if (!validTime(ms)) return "4K • No valid timing received"
            var time = String.format(java.util.Locale.ROOT, "%.2f", ms)
            if (ms < 16.6 && time == "16.60") time = "<16.60"
            return "4K median $time ms • " + if (ms < 16.6) "Pass" else "Over budget"
        }

        @JvmStatic fun validTime(ms: Double) = ms > 0 && ms.isFinite()
    }
}
