package studio.omnilens.engine

import android.app.ActivityManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.os.*
import android.util.Log

/** Only the 256px portrait input and mask cross Binder. */
class NativeWorker : Service() {
    private val thread = HandlerThread("native-jobs")
    private lateinit var inbox: Messenger

    override fun onCreate() {
        super.onCreate()
        thread.start()
        inbox = Messenger(Handler(thread.looper, ::runJob))
    }

    private fun benchmark(data: Bundle) {
        val manager = getSystemService(ActivityManager::class.java)
        if (manager == null) {
            data.putString("failure", NativeFailure.START.name)
            return
        }
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        if (!NativeFailure.benchmarkFits(memory.lowMemory, memory.availMem, memory.threshold)) {
            data.putString("failure", NativeFailure.MEMORY.name)
            return
        }
        System.loadLibrary("core_engine")
        data.putDouble("ms", Lab.process(null, 0, 0, 0f, 0f, 0f, 0f))
    }

    private fun runJob(request: Message): Boolean {
        val data = Bundle()
        try {
            val image = request.data.getParcelable<Bitmap>("image")
            ExitReport.mark(this, if (image == null) ExitTask.BENCHMARK else ExitTask.PORTRAIT)
            if (image == null) benchmark(data) else data.putParcelable("mask", Portrait.mask(this, image))
        } catch (error: Throwable) {
            val reason = when (error) {
                is Portrait.InvalidModel -> NativeFailure.MODEL
                is Portrait.NoSubject -> NativeFailure.SUBJECT
                is OutOfMemoryError -> NativeFailure.MEMORY
                is LinkageError -> NativeFailure.LIBRARY
                is Exception -> NativeFailure.PROCESS
                else -> throw error
            }
            data.putString("failure", reason.name)
            if (reason != NativeFailure.MODEL && reason != NativeFailure.SUBJECT)
                Log.e("OmniLens", "Native task failed", error)
        } finally {
            ExitReport.mark(this, null)
        }
        try {
            request.replyTo?.send(Message.obtain().also { it.data = data })
        } catch (_: RemoteException) {
            // The editor may have closed while inference ran.
        }
        return true
    }

    override fun onBind(intent: Intent): IBinder = inbox.binder
    override fun onDestroy() {
        thread.quitSafely()
        super.onDestroy()
    }
}
