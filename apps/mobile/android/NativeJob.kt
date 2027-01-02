package studio.omnilens.engine

import android.app.Activity
import android.content.*
import android.graphics.Bitmap
import android.os.*
import java.util.function.Consumer

class NativeJob(
    private val owner: Activity,
    private val source: Bitmap?,
    private val callback: Consumer<Bundle>
) : ServiceConnection {
    private var closed = false
    private var bound = false
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { fail(NativeFailure.TIMEOUT) }

    fun start() {
        bound = try {
            owner.bindService(Intent(owner, NativeWorker::class.java), this, Context.BIND_AUTO_CREATE)
        } catch (_: RuntimeException) {
            false
        }
        if (bound) handler.postDelayed(timeout, 60000) else fail(NativeFailure.START)
    }

    private fun receive(reply: Message): Boolean {
        if (closed) return true
        val data = try {
            reply.data.also {
                it.getString("failure")
                if (source != null) it.getParcelable<Bitmap>("mask")
            }
        } catch (_: OutOfMemoryError) {
            fail(NativeFailure.MEMORY)
            return true
        } catch (_: RuntimeException) {
            fail(NativeFailure.TRANSFER)
            return true
        }
        finish(data)
        return true
    }

    override fun onServiceConnected(name: ComponentName, binder: IBinder) {
        if (closed) return
        try {
            val message = Message.obtain()
            message.replyTo = Messenger(Handler(Looper.getMainLooper(), ::receive))
            if (source != null) message.data.putParcelable("image",
                Bitmap.createScaledBitmap(source, 256, 256, true))
            Messenger(binder).send(message)
        } catch (_: OutOfMemoryError) {
            fail(NativeFailure.MEMORY)
        } catch (_: RemoteException) {
            fail(NativeFailure.TRANSFER)
        } catch (_: RuntimeException) {
            fail(NativeFailure.TRANSFER)
        }
    }

    override fun onNullBinding(name: ComponentName) = fail(NativeFailure.START)
    override fun onServiceDisconnected(name: ComponentName) = fail(NativeFailure.STOPPED)
    override fun onBindingDied(name: ComponentName) = fail(NativeFailure.STOPPED)

    fun close() {
        if (closed) return
        closed = true
        handler.removeCallbacks(timeout)
        if (bound) owner.unbindService(this)
    }

    private fun fail(reason: NativeFailure) = finish(Bundle().apply { putString("failure", reason.name) })

    private fun finish(data: Bundle) {
        if (closed) return
        close()
        callback.accept(data)
    }
}
