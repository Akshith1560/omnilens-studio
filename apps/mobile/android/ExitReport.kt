package studio.omnilens.engine

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.text.DateFormat
import java.util.Date

object ExitReport {
    @Volatile private var version = 0L

    private fun build(context: Context): Long {
        if (version == 0L) {
            try {
                version = context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
            } catch (_: PackageManager.NameNotFoundException) {
                return 0
            } catch (_: RuntimeException) {
                return 0
            }
        }
        return version
    }

    @JvmStatic fun mark(context: Context, task: ExitTask?) {
        if (Build.VERSION.SDK_INT < 30) return
        try {
            context.getSystemService(ActivityManager::class.java)?.setProcessStateSummary(task?.summary(build(context)))
        } catch (_: RuntimeException) {
            // Rate-limited diagnostics must never stop an edit.
        }
    }

    @JvmStatic fun report(context: Context, last: String?) =
        ExitTask.report(build(context), Build.VERSION.SDK_INT, read(context), last)

    private fun read(context: Context): String {
        if (Build.VERSION.SDK_INT < 30) return "Android 11 or later is required for exit history."
        try {
            val manager = context.getSystemService(ActivityManager::class.java)
                ?: return "Android exit history is unavailable."
            val time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            val report = StringBuilder()
            var count = 0
            for (exit in manager.getHistoricalProcessExitReasons(context.packageName, 0, 32)) {
                val reason = when (exit.reason) {
                    ApplicationExitInfo.REASON_CRASH -> "App crash"
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native crash"
                    ApplicationExitInfo.REASON_ANR -> "Stopped responding"
                    ApplicationExitInfo.REASON_LOW_MEMORY -> "Low memory"
                    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "Resource limit"
                    ApplicationExitInfo.REASON_SIGNALED -> "Stopped by signal " + exit.status
                    else -> continue
                }
                val worker = exit.processName == context.packageName + ":native_jobs"
                val task = ExitTask.describe(exit.processStateSummary)
                report.append(time.format(Date(exit.timestamp))).append(" • ")
                    .append(if (worker) "4K / portrait worker" else "Studio")
                if (task.isNotEmpty()) report.append(" • Last reported task: ").append(task)
                report.append("\n").append(reason).append(ExitTask.memory(exit.pss)).append("\n\n")
                if (++count == 5) break
            }
            if (count == 0) return "No matching failures in the available Android history. Some exits may be missing."
            return report.append("Older records may lack build numbers. Task labels and memory samples can be stale and do not establish the cause.").toString()
        } catch (_: RuntimeException) {
            return "Android could not provide exit history."
        }
    }
}
