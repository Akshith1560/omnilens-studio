package studio.omnilens.engine

import android.app.Activity
import android.graphics.*
import android.hardware.*
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.view.*
import android.widget.*
import java.util.Locale
import kotlin.math.abs

class Guide(activity: Activity, stage: FrameLayout, private val view: SurfaceView) : SensorEventListener {
    private val sensors = activity.getSystemService(SensorManager::class.java)
    private val rotation = sensors?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val main = Handler(Looper.getMainLooper())
    private val coach = FramingCoach()
    private val trigger = AutoShutter()
    private var speech: TextToSpeech? = null
    private var voiceReady = false
    private var voiceGeneration = 0
    private var active = false
    private var waiting = false
    private var epoch = 0
    private var toggle: Button? = null
    private var capture: Runnable? = null
    private var last = 0L
    private var score = ""
    private var target: IntArray? = null
    private val sample = Bitmap.createBitmap(96, 128, Bitmap.Config.ARGB_8888)
    private val overlay = ImageView(activity).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        alpha = 0.32f
        stage.addView(this)
    }
    private val hud = TextView(activity).apply {
        setTextColor(Color.WHITE)
        setBackgroundColor(0xbb101216.toInt())
        setPadding(18, 12, 18, 12)
        textSize = 13f
        stage.addView(this, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
    }

    private fun notifyUser(message: String) =
        Toast.makeText(view.context, message, Toast.LENGTH_SHORT).show()

    fun speakingEnabled() = speech != null

    fun silence() {
        voiceGeneration++
        voiceReady = false
        coach.reset()
        speech?.stop()
        speech?.shutdown()
        speech = null
    }

    fun toggleVoice() {
        if (speech != null) return silence()
        if (target == null) return notifyUser("Choose a reference first")
        val token = ++voiceGeneration
        speech = TextToSpeech(view.context.applicationContext) { status ->
            main.post {
                val engine = speech ?: return@post
                if (token != voiceGeneration) return@post
                if (status == TextToSpeech.SUCCESS && engine.voices?.any {
                        !it.isNetworkConnectionRequired && it.locale.language == "en" &&
                            engine.setVoice(it) == TextToSpeech.SUCCESS
                    } == true) {
                    voiceReady = true
                } else {
                    silence()
                    notifyUser("Offline English voice unavailable")
                }
            }
        }
    }

    fun bind(button: Button, action: Runnable) {
        toggle = button
        capture = action
        button.setOnClickListener {
            if (target == null) {
                notifyUser("Pro → Choose reference first")
                return@setOnClickListener
            }
            epoch++
            trigger.arm(!trigger.armed())
            button.text = if (trigger.armed()) "Cancel auto" else "Auto shot"
        }
    }

    fun cancel() {
        epoch++
        trigger.arm(false)
        toggle?.text = "Auto shot"
    }

    fun fit(w: Int, h: Int) {
        overlay.layoutParams = FrameLayout.LayoutParams(w, h, Gravity.CENTER)
    }

    fun start() {
        active = true
        if (rotation != null) sensors?.registerListener(this, rotation, SensorManager.SENSOR_DELAY_UI)
        main.removeCallbacks(check)
        main.post(check)
    }

    fun stop() {
        silence()
        cancel()
        active = false
        sensors?.unregisterListener(this)
        main.removeCallbacks(check)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private val matrix = FloatArray(9)
    private val angles = FloatArray(3)
    private val camera = FloatArray(9)

    override fun onSensorChanged(event: SensorEvent) {
        val now = SystemClock.elapsedRealtime()
        if (now - last < 100) return
        last = now
        SensorManager.getRotationMatrixFromVector(matrix, event.values)
        SensorManager.remapCoordinateSystem(matrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, camera)
        SensorManager.getOrientation(camera, angles)
        hud.text = String.format(Locale.US, "Yaw %.0f°   Pitch %.0f°   Roll %.0f°%s",
            Math.toDegrees(angles[0].toDouble()), Math.toDegrees(angles[1].toDouble()),
            Math.toDegrees(angles[2].toDouble()), score)
    }

    fun set(reference: Bitmap?) {
        silence()
        cancel()
        score = ""
        target = null
        overlay.setImageBitmap(reference)
        if (reference == null) return
        val crop = Bitmap.createBitmap(96, 128, Bitmap.Config.ARGB_8888)
        val scale = maxOf(96f / reference.width, 128f / reference.height)
        val transform = Matrix().apply {
            setScale(scale, scale)
            postTranslate((96 - reference.width * scale) / 2, (128 - reference.height * scale) / 2)
        }
        Canvas(crop).drawBitmap(reference, transform, Paint(Paint.FILTER_BITMAP_FLAG))
        target = edges(crop)
    }

    // PixelCopy callbacks and reference updates both run on the main thread.
    private val pixels = IntArray(96 * 128)
    private fun edges(image: Bitmap): IntArray {
        image.getPixels(pixels, 0, 96, 0, 0, 96, 128)
        for (i in pixels.indices) {
            val c = pixels[i]
            pixels[i] = (Color.red(c) + 2 * Color.green(c) + Color.blue(c)) / 4
        }
        val outline = IntArray(pixels.size)
        for (y in 1..126) for (x in 1..94) {
            val i = y * 96 + x
            val gradient = abs(pixels[i + 1] - pixels[i - 1]) + abs(pixels[i + 96] - pixels[i - 96])
            if (gradient > 55) outline[i] = 1
        }
        return outline
    }

    private fun onFrame(token: Int, result: Int) {
        waiting = false
        val reference = target ?: return
        if (token != epoch || !active) return
        if (result != PixelCopy.SUCCESS || !view.hasWindowFocus()) {
            trigger.reset()
            coach.reset()
            return
        }
        val current = edges(sample)
        var either = 0
        var both = 0
        for (i in current.indices) {
            either += reference[i] or current[i]
            both += reference[i] and current[i]
        }
        val cue = FramingCoach.cue(reference, current, 96)
        score = if (cue.isEmpty()) "" else "\n$cue  ·  ${Math.round(100f * both / either)}%"
        if (voiceReady && coach.shouldSpeak(cue, SystemClock.elapsedRealtime())) {
            speech?.speak(cue, TextToSpeech.QUEUE_FLUSH, null, "framing")
        }
        if (rotation == null) hud.text = score
        if (trigger.update(SystemClock.elapsedRealtime(), both, either)) {
            cancel()
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            capture?.run()
        }
    }

    private val check = object : Runnable {
        override fun run() {
            if (!active) return
            if (target != null && !waiting && view.holder.surface.isValid) {
                val token = epoch
                waiting = true
                try {
                    PixelCopy.request(view, sample, { onFrame(token, it) }, main)
                } catch (_: IllegalArgumentException) {
                    waiting = false
                    trigger.reset()
                }
            }
            main.postDelayed(this, 200)
        }
    }
}
