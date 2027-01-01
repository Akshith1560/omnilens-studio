package studio.omnilens.engine

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.*
import android.widget.*
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.math.roundToInt

internal class PortraitTools(
    val segment: (Context, Bitmap) -> Bitmap,
    val composite: (Bitmap, Bitmap, Int) -> Bitmap
)

class Lab : Activity() {
    companion object {
        init { System.loadLibrary("core_engine") }
        @JvmStatic private external fun process(
            rgba: ByteBuffer?, w: Int, h: Int, ev: Float, sat: Float, grade: Float, detail: Float
        ): Double
        private const val OPEN = 1
        private const val SAVE = 2
        private const val CAMERA = 3
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val defaults = intArrayOf(50, 50, 0, 0)
    private val sliders = mutableListOf<SeekBar>()
    private val orange = 0xffff672e.toInt()
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var compare: Button
    private lateinit var preview: ImageView
    private lateinit var source: Bitmap
    private lateinit var result: Bitmap
    private var mask: Bitmap? = null
    private var portrait = 0
    private var original = false
    private var busy = false

    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun row() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        root.addView(this, -1, dp(48))
    }

    private fun button(parent: LinearLayout, title: String, hot: Boolean = false, action: () -> Unit) =
        Button(this).apply {
            isAllCaps = false
            text = title
            textSize = 14f
            setPadding(0, 0, 0, 0)
            setTextColor(if (hot) Color.BLACK else Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(if (hot) orange else 0xff202329.toInt())
            }
            setOnClickListener { if (!busy) action() }
            parent.addView(this, LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                setMargins(dp(3), 0, dp(3), 0)
            })
        }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xff0e1014.toInt())
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                    view.setPadding(dp(14) + bars.left, bars.top + dp(6), dp(14) + bars.right, bars.bottom + dp(8))
                } else {
                    @Suppress("DEPRECATION")
                    view.setPadding(dp(14), insets.systemWindowInsetTop + dp(6), dp(14), insets.systemWindowInsetBottom + dp(8))
                }
                insets
            }
        }
        setContentView(root)
        val header = row()
        header.addView(label("OmniLens", 25, Color.WHITE).apply { typeface = Typeface.DEFAULT_BOLD },
            LinearLayout.LayoutParams(0, -1, 1f))
        header.addView(label(edition, 12, orange))
        preview = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            contentDescription = "Processed image preview"
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        root.addView(preview, LinearLayout.LayoutParams(-1, 0, 1f))
        status = label("Select a photo or adjust the test chart", 13, 0xffc5ced9.toInt())
        root.addView(status, -1, dp(38))
        listOf("Exposure", "Saturation", "Cross film", "Detail").forEachIndexed(::addSlider)
        val controls = row()
        compare = button(controls, "Original") { show(!original) }
        button(controls, "Reset") {
            portrait = 0
            sliders.forEachIndexed { index, bar -> bar.progress = defaults[index] }
            render()
        }
        button(controls, "4K test") {
            runTask("Running 4K test • 7 timed frames", "4K unavailable on this GPU") {
                val ms = process(null, 0, 0, 0f, 0f, 0f, 0f)
                check(ms >= 0)
                finishTask("4K median  %.2f ms   •   %s".format(ms, if (ms < 16.6) "Pass" else "Over 16.6 ms"))
            }
        }
        val tools: PortraitTools? = portraitTools
        if (tools != null) {
            val effects = row()
            button(effects, "AI portrait") {
                AlertDialog.Builder(this).setTitle("On-device portrait")
                    .setItems(arrayOf("Off", "Cut out person", "Blur background", "Color pop")) { _, index ->
                        portrait = index
                        render()
                    }.show()
            }
            button(effects, "Camera", true) {
                startActivityForResult(Intent().setClassName(this, "$packageName.Capture"), CAMERA)
            }
        }
        val actions = row()
        button(actions, "Open photo") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                .addCategory(Intent.CATEGORY_OPENABLE), OPEN)
        }
        button(actions, "Save PNG", true) {
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("image/png")
                .putExtra(Intent.EXTRA_TITLE, "OmniLens.png"), SAVE)
        }
        source = testChart()
        result = source
        show(false)
    }

    private fun addSlider(index: Int, name: String) {
        val line = row()
        line.addView(label(name, 14, Color.WHITE), dp(84), -1)
        val value = label("0%", 13, 0xffd5dae2.toInt())
        val slider = SeekBar(this).apply {
            max = 100
            contentDescription = name
            progressTintList = ColorStateList.valueOf(orange)
            thumbTintList = progressTintList
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = render()
                override fun onProgressChanged(bar: SeekBar, x: Int, user: Boolean) {
                    value.text = when (index) {
                        0 -> "%+.1f".format((x - 50) / 16.67)
                        1 -> "${2 * x}%"
                        else -> "$x%"
                    }
                }
            })
            progress = defaults[index]
        }
        sliders.add(slider)
        line.addView(slider, LinearLayout.LayoutParams(0, -1, 1f))
        line.addView(value, dp(48), -1)
    }

    private fun testChart(): Bitmap {
        val bitmap = Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        val colors = listOf("#25284b", "#386ec9", "#21b697", "#e5c66d", "#ed6237", "#7e2942")
        paint.shader = LinearGradient(0f, 0f, 900f, 0f, colors.map(Color::parseColor).toIntArray(), null, Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
        paint.shader = null
        repeat(12) {
            val x = it * 255 / 11
            paint.color = Color.rgb(x, x, x)
            canvas.drawRect(it * 75f, 490f, (it + 1) * 75f, 600f, paint)
        }
        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        repeat(8) { canvas.drawCircle(450f, 245f, 40f + it * 22f, paint) }
        return bitmap
    }

    private fun show(useOriginal: Boolean) {
        original = useOriginal
        compare.text = if (original) "Edited" else "Original"
        preview.setImageBitmap(if (original) source else result)
    }

    private fun lock(value: Boolean, message: String) {
        busy = value
        status.text = message
        sliders.forEach { it.isEnabled = !value }
    }

    private fun finishTask(message: String, update: () -> Unit = {}) = runOnUiThread {
        if (!isDestroyed && !isFinishing) {
            lock(false, message)
            update()
        }
    }

    private fun runTask(message: String, failure: String, task: () -> Unit) {
        lock(true, message)
        worker.execute {
            try { task() }
            catch (_: Exception) { finishTask(failure) }
            catch (_: LinkageError) { finishTask(failure) }
        }
    }

    private fun render() {
        if (busy) return
        show(false)
        val (exposure, saturation, film, detail) = sliders.map { it.progress }
        val mode = portrait
        runTask(if (mode == 0) "Rendering on device…" else "Segmenting portrait…", "Edit failed") {
            val w = source.width
            val h = source.height
            val bytes = ByteBuffer.allocateDirect(w * h * 4)
            source.copyPixelsToBuffer(bytes)
            bytes.rewind()
            val code = process(bytes, w, h, (exposure - 50) * 0.06f, saturation / 50f, film / 100f, detail / 100f)
            if (code != 0.0) {
                finishTask("GPU unavailable • edit failed $code")
                return@runTask
            }
            val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bytes.rewind()
            output.copyPixelsFromBuffer(bytes)
            val tools: PortraitTools? = portraitTools
            val edited = if (mode != 0 && tools != null) {
                try {
                    val alpha = mask ?: tools.segment(this, source).also { mask = it }
                    tools.composite(output, alpha, mode)
                } catch (_: Exception) { null }
                catch (_: LinkageError) { null }
            } else output
            finishTask(if (edited == null) "Portrait unavailable • try a clearer face" else "$w × $h   •   Edited") {
                if (edited == null) portrait = 0
                result = edited ?: output
                show(false)
            }
        }
    }

    override fun onActivityResult(req: Int, code: Int, data: Intent?) {
        super.onActivityResult(req, code, data)
        if (code != RESULT_OK || data == null) return
        val uri = (if (req == CAMERA) data.getStringExtra("original")?.let(Uri::parse) ?: data.data else data.data) ?: return
        runTask(if (req == SAVE) "Saving…" else "Opening…", "Could not open or save this file") {
            if (req == SAVE) {
                checkNotNull(contentResolver.openOutputStream(uri)).use {
                    check(result.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
                finishTask("Saved edited PNG")
            } else {
                val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                    val w = info.size.width
                    val h = info.size.height
                    val scale = minOf(1.0, 1600.0 / maxOf(w, h))
                    decoder.setTargetSize(maxOf(1, (w * scale).toInt()), maxOf(1, (h * scale).toInt()))
                }
                val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
                Canvas(flat).apply {
                    drawColor(Color.BLACK)
                    drawBitmap(bitmap, 0f, 0f, null)
                }
                finishTask("") {
                    mask = null
                    portrait = 0
                    source = flat
                    result = flat
                    render()
                }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
