package studio.omnilens.engine

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.hardware.camera2.*
import android.hardware.camera2.CameraCharacteristics as Caps
import android.hardware.camera2.CaptureRequest as Request
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.os.*
import android.util.Range
import android.util.Size
import android.view.*
import android.widget.*
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt

class Capture : Activity(), SurfaceHolder.Callback {
    private val rotation = JpegRotation()
    private val orientation by lazy {
        object : OrientationEventListener(this) {
            override fun onOrientationChanged(degrees: Int) {
                if (active) rotation.update(degrees)
            }
        }
    }
    private val ui = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private lateinit var guide: Guide
    private lateinit var finder: SurfaceView
    private lateinit var lines: View
    private lateinit var stage: FrameLayout
    private lateinit var info: TextView
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var reader: ImageReader? = null
    private var caps: Caps? = null
    private var preview: Size? = null
    private var generation = 0
    private var active = false
    private var opening = false
    private var taking = false
    private var saving = false
    private var torch = false
    private var locked = false
    private var macro = false
    private var sensorISO = 0
    private var shutter = 0L
    private var zoom = 1f
    private var maxZoom = 1f
    private var compensation = 0

    private fun settings() {
        guide.cancel()
        if (caps == null || taking) return
        val choices = arrayOf("Automatic", "Close focus • 24 fps preview", "ISO 100 • 1/125 s",
            "ISO 400 • 1/250 s", "ISO 800 • 1/500 s", "Choose reference", "Clear reference",
            "Recover pending JPEG", if (guide.speakingEnabled()) "Disable voice coach" else "Enable voice coach")
        AlertDialog.Builder(this).setTitle("Capture controls").setItems(choices) { _, item ->
            when (item) {
                5 -> startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), 44)
                6 -> guide.set(null)
                7 -> save(null)
                8 -> guide.toggleVoice()
                else -> configure(item)
            }
        }.show()
    }

    private fun configure(item: Int) {
        val camera = caps ?: return
        if (item == 1) {
            val near = camera[Caps.CONTROL_AF_AVAILABLE_MODES]?.contains(Request.CONTROL_AF_MODE_MACRO)
            val fps = camera[Caps.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES]?.contains(Range(24, 24))
            if (near != true || fps != true) {
                info.text = "Macro + fixed 24 fps unavailable on this camera"
                return
            }
        }
        var iso = 0
        var time = 0L
        if (item >= 2) {
            iso = intArrayOf(100, 400, 800)[item - 2]
            time = 1_000_000_000L / intArrayOf(125, 250, 500)[item - 2]
            val manual = camera[Caps.REQUEST_AVAILABLE_CAPABILITIES]?.contains(Caps.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)
            if (manual != true || camera[Caps.SENSOR_INFO_SENSITIVITY_RANGE]?.contains(iso) != true ||
                camera[Caps.SENSOR_INFO_EXPOSURE_TIME_RANGE]?.contains(time) != true) {
                info.text = "Manual setting unavailable"
                return
            }
        }
        macro = item == 1
        sensorISO = iso
        shutter = time
        locked = false
        repeatPreview()
    }

    override fun onActivityResult(req: Int, result: Int, data: Intent?) {
        super.onActivityResult(req, result, data)
        if (req != 44 || result != RESULT_OK) return
        val uri = data?.data ?: return
        io.execute {
            try {
                val reference = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { d, i, _ ->
                    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    d.setTargetSampleSize(maxOf(1, maxOf(i.size.width, i.size.height) / 1024))
                }
                ui.post { if (!isDestroyed) guide.set(reference) }
            } catch (_: Exception) {
                ui.post { if (!isDestroyed) info.text = "Reference unavailable" }
            }
        }
    }

    private fun control(row: LinearLayout, title: String, action: () -> Unit = {}) = Button(this).apply {
        text = title
        isAllCaps = false
        textSize = 14f
        setPadding(0, 0, 0, 0)
        setOnClickListener { action() }
        row.addView(this, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun row(parent: LinearLayout) = LinearLayout(this).also { parent.addView(it, -1, -2) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setOnApplyWindowInsetsListener { v, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                    v.setPadding(12 + bars.left, bars.top, 12 + bars.right, bars.bottom)
                } else {
                    @Suppress("DEPRECATION")
                    v.setPadding(12, insets.systemWindowInsetTop, 12, insets.systemWindowInsetBottom)
                }
                insets
            }
        }
        info = TextView(this).apply {
            gravity = Gravity.CENTER
            text = "Opening rear camera…"
            setPadding(0, 24, 0, 24)
        }
        root.addView(info, -1, -2)
        stage = FrameLayout(this)
        root.addView(stage, LinearLayout.LayoutParams(-1, 0, 1f))
        finder = SurfaceView(this)
        stage.addView(finder)
        lines = object : View(this) {
            private val pen = Paint().apply { color = 0x99ffffff.toInt(); strokeWidth = 2f }
            override fun onDraw(canvas: Canvas) {
                val w = width.toFloat()
                val h = height.toFloat()
                for (i in 1..2) {
                    canvas.drawLine(w * i / 3, 0f, w * i / 3, h, pen)
                    canvas.drawLine(0f, h * i / 3, w, h * i / 3, pen)
                }
            }
        }
        guide = Guide(this, stage, finder)
        stage.addView(lines)
        finder.holder.addCallback(this)
        stage.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fit() }
        val tools = row(root)
        control(tools, "Grid") { lines.visibility = if (lines.isShown) View.INVISIBLE else View.VISIBLE }
        control(tools, "Light") {
            if (caps?.get(Caps.FLASH_INFO_AVAILABLE) == true) {
                torch = !torch
                repeatPreview()
            } else info.text = "Light unavailable"
        }
        control(tools, "AE lock") {
            if (caps?.get(Caps.CONTROL_AE_LOCK_AVAILABLE) == true) {
                locked = !locked
                repeatPreview()
            } else info.text = "Exposure lock unavailable"
        }
        guide.bind(control(tools, "Auto shot"), Runnable { shoot() })
        val zooms = row(root)
        for (z in floatArrayOf(1f, 1.5f, 2f)) control(zooms, "${z}×") {
            zoom = Zoom.limit(z, maxZoom)
            repeatPreview()
        }
        val exposure = SeekBar(this).apply {
            contentDescription = "Exposure compensation"
            max = 100
            progress = 50
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
                override fun onProgressChanged(bar: SeekBar, p: Int, user: Boolean) {
                    if (!user) return
                    val range = caps?.get(Caps.CONTROL_AE_COMPENSATION_RANGE) ?: return
                    compensation = ((p - 50) / 50f * (if (p < 50) -range.lower else range.upper)).roundToInt()
                    repeatPreview()
                }
            })
        }
        root.addView(exposure, -1, -2)
        val actions = row(root)
        control(actions, "Pro") { settings() }
        control(actions, "Studio") { if (!taking) finish() }
        control(actions, "Capture") { shoot() }.setBackgroundColor(0xffff672e.toInt())
        setContentView(root)
        if (!allowed()) requestPermissions(arrayOf(Manifest.permission.CAMERA), 1)
    }

    private fun allowed() = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, grants: IntArray) {
        super.onRequestPermissionsResult(code, names, grants)
        if (code != 1) return
        if (allowed()) open() else fail("Camera permission required for capture")
    }

    override fun onResume() {
        super.onResume()
        rotation.reset()
        active = true
        if (orientation.canDetectOrientation()) orientation.enable()
        guide.start()
        open()
    }

    override fun onPause() {
        active = false
        orientation.disable()
        guide.stop()
        close()
        super.onPause()
    }

    override fun onDestroy() {
        io.shutdown()
        super.onDestroy()
    }

    override fun surfaceCreated(holder: SurfaceHolder) = open()
    override fun surfaceChanged(holder: SurfaceHolder, fmt: Int, w: Int, h: Int) = open()
    override fun surfaceDestroyed(holder: SurfaceHolder) = close()

    private fun close() {
        generation++
        opening = false
        if (!saving) taking = false
        session?.close()
        session = null
        device?.close()
        device = null
        reader?.close()
        reader = null
    }

    private fun fail(message: String) {
        close()
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }

    private fun fit() {
        val size = preview ?: return
        if (stage.width == 0 || stage.height == 0) return
        val scale = minOf(stage.width.toFloat() / size.height, stage.height.toFloat() / size.width)
        val w = (size.height * scale).roundToInt()
        val h = (size.width * scale).roundToInt()
        guide.fit(w, h)
        for (view in listOf(finder, lines)) view.layoutParams = FrameLayout.LayoutParams(w, h, Gravity.CENTER)
    }

    private fun open() {
        if (!active || opening || device != null || !allowed() || !finder.holder.surface.isValid) return
        opening = true
        val token = ++generation
        try {
            val manager = checkNotNull(getSystemService(CameraManager::class.java))
            val id = manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it)[Caps.LENS_FACING] == Caps.LENS_FACING_BACK
            } ?: return fail("Rear camera unavailable")
            val camera = manager.getCameraCharacteristics(id)
            caps = camera
            maxZoom = Zoom.limit(2f, camera[Caps.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM] ?: 1f)
            if (Build.VERSION.SDK_INT >= 30) {
                camera[Caps.CONTROL_ZOOM_RATIO_RANGE]?.let { maxZoom = Zoom.limit(maxZoom, it.upper) }
            }
            val map = checkNotNull(camera[Caps.SCALER_STREAM_CONFIGURATION_MAP])
            val jpeg = map.getOutputSizes(ImageFormat.JPEG).maxBy { it.width.toLong() * it.height }
            val ratio = jpeg.width.toDouble() / jpeg.height
            val size = map.getOutputSizes(SurfaceHolder::class.java).minBy {
                val penalty = if (it.width > 1920 || it.height > 1080) 100 else 0
                penalty + abs(it.width.toDouble() / it.height - ratio) * 10 + abs(it.width - 1280) / 3000.0
            }
            preview = size
            finder.holder.setFixedSize(size.width, size.height)
            fit()
            val images = ImageReader.newInstance(jpeg.width, jpeg.height, ImageFormat.JPEG, 2)
            reader = images
            images.setOnImageAvailableListener({ if (token == generation) receive(it) }, ui)
            manager.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(cam: CameraDevice) {
                    if (token != generation) return cam.close()
                    device = cam
                    try {
                        val outputs = listOf(finder.holder.surface, images.surface).map(::OutputConfiguration)
                        val callback = object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(s: CameraCaptureSession) {
                                if (token != generation) return s.close()
                                session = s
                                repeatPreview()
                            }
                            override fun onConfigureFailed(s: CameraCaptureSession) {
                                if (token == generation) fail("Unsupported camera stream combination")
                            }
                        }
                        cam.createCaptureSession(SessionConfiguration(SessionConfiguration.SESSION_REGULAR,
                            outputs, mainExecutor, callback))
                    } catch (_: Exception) { fail("Preview unavailable") }
                }
                override fun onDisconnected(cam: CameraDevice) {
                    cam.close()
                    if (token == generation) fail("Camera disconnected")
                }
                override fun onError(cam: CameraDevice, err: Int) {
                    cam.close()
                    if (token == generation) fail("Camera error $err")
                }
            }, ui)
        } catch (_: Exception) { fail("Camera unavailable") }
    }

    private fun request(still: Boolean): Request {
        val camera = checkNotNull(caps)
        val template = if (still) CameraDevice.TEMPLATE_STILL_CAPTURE else CameraDevice.TEMPLATE_PREVIEW
        val builder = checkNotNull(device).createCaptureRequest(template)
        builder.addTarget(if (still) checkNotNull(reader).surface else finder.holder.surface)
        zoom = Zoom.limit(zoom, maxZoom)
        if (Build.VERSION.SDK_INT >= 30 && camera[Caps.CONTROL_ZOOM_RATIO_RANGE] != null) {
            builder.set(Request.CONTROL_ZOOM_RATIO, zoom)
        } else {
            val rect = Rect(checkNotNull(camera[Caps.SENSOR_INFO_ACTIVE_ARRAY_SIZE]))
            rect.inset(Zoom.inset(rect.width(), zoom), Zoom.inset(rect.height(), zoom))
            builder.set(Request.SCALER_CROP_REGION, rect)
        }
        builder.set(Request.CONTROL_AE_EXPOSURE_COMPENSATION, compensation)
        if (macro) {
            builder.set(Request.CONTROL_AF_MODE, Request.CONTROL_AF_MODE_MACRO)
            builder.set(Request.CONTROL_AE_TARGET_FPS_RANGE, Range(24, 24))
        }
        if (sensorISO != 0) {
            builder.set(Request.CONTROL_AE_MODE, Request.CONTROL_AE_MODE_OFF)
            builder.set(Request.SENSOR_SENSITIVITY, sensorISO)
            builder.set(Request.SENSOR_EXPOSURE_TIME, shutter)
        } else if (locked) builder.set(Request.CONTROL_AE_LOCK, true)
        if (torch) builder.set(Request.FLASH_MODE, Request.FLASH_MODE_TORCH)
        if (still) {
            builder.set(Request.JPEG_ORIENTATION, rotation.rear(checkNotNull(camera[Caps.SENSOR_ORIENTATION])))
            builder.set(Request.JPEG_QUALITY, 100.toByte())
        }
        return builder.build()
    }

    private fun repeatPreview() {
        guide.cancel()
        val current = session ?: return
        if (taking) return
        try {
            current.setRepeatingRequest(request(false), null, ui)
            val step = caps?.get(Caps.CONTROL_AE_COMPENSATION_STEP)?.toFloat() ?: 0f
            val mode = when {
                macro -> "MACRO 24   "
                sensorISO != 0 -> "ISO $sensorISO   "
                else -> ""
            }
            info.text = mode + "%.2f×   •   %+.1f EV%s%s".format(zoom, compensation * step,
                if (locked) "   LOCK" else "", if (torch) "   LIGHT" else "")
        } catch (_: Exception) { fail("Preview settings unavailable") }
    }

    private fun shoot() {
        guide.cancel()
        val current = session ?: return
        if (taking) return
        if (Build.VERSION.SDK_INT >= 29 &&
            (getSystemService(PowerManager::class.java)?.currentThermalStatus ?: 0) >= PowerManager.THERMAL_STATUS_SEVERE) {
            info.text = "Phone is hot • let it cool before shooting"
            return
        }
        guide.silence()
        taking = true
        info.text = "Capturing…"
        val token = generation
        try {
            current.capture(request(true), object : CameraCaptureSession.CaptureCallback() {
                override fun onCaptureFailed(s: CameraCaptureSession, r: Request, f: CaptureFailure) {
                    if (token == generation && !saving) retry("Capture failed • retry")
                }
            }, ui)
        } catch (_: Exception) { retry("Capture failed • retry") }
    }

    private fun receive(reader: ImageReader) {
        try {
            val bytes = reader.acquireNextImage()?.use { image ->
                val buffer = image.planes[0].buffer
                ByteArray(buffer.remaining()).also { buffer.get(it) }
            } ?: return
            save(bytes)
        } catch (_: Exception) { retry("Capture failed • retry") }
    }

    private fun retry(message: String) {
        saving = false
        taking = false
        info.text = message
    }

    private fun save(bytes: ByteArray?) {
        if (saving) return
        taking = true
        saving = true
        info.text = if (bytes == null) "Checking pending photos…" else "Saving original…"
        io.execute {
            try {
                val uri = CaptureQueue.save(File(noBackupFilesDir, "captures"), bytes, PhotoPublisher(this))
                ui.post {
                    if (isDestroyed) return@post
                    if (uri == null) retry("No pending photos")
                    else {
                        setResult(RESULT_OK, Intent().putExtra("original", uri))
                        finish()
                    }
                }
            } catch (_: Exception) {
                ui.post { if (!isDestroyed) retry("Save failed • check storage and Pro → Recover") }
            }
        }
    }
}
