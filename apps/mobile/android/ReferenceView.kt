package studio.omnilens.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.widget.ImageView
import kotlin.math.atan2
import kotlin.math.hypot

class ReferenceView(context: Context, private val changed: Runnable) : ImageView(context) {
    @JvmField val frame = OverlayGeometry()
    @JvmField var side = OverlaySides.LEFT
    @JvmField var locked = false
    @JvmField var adjusting = false
    private val divider = Paint().apply {
        color = 0xff65ffec.toInt()
        strokeWidth = 2 * resources.displayMetrics.density
    }
    private val clip = FloatArray(4)
    private var split = false
    private var mirrored = false
    private var fraction = .5f
    private var opacity = 32
    private var previousX = 0f
    private var previousY = 0f
    private var previousAngle = 0f
    private var span = -1f

    init {
        scaleType = ScaleType.CENTER_CROP
        opacity(opacity)
    }

    fun mirrored() = mirrored
    fun mirror(value: Boolean) {
        mirrored = value
        invalidate()
    }

    fun split() = split
    fun split(enabled: Boolean) {
        split = enabled
        fraction = .5f
        opacity(opacity)
        invalidate()
    }

    fun opacity() = opacity
    fun opacity(value: Int) {
        opacity = value
        alpha = if (split) 1f else value / 100f
    }

    fun transform(canvas: Canvas, w: Int, h: Int) {
        canvas.translate(frame.x * w, frame.y * h)
        canvas.scale(frame.scale, frame.scale)
        if (frame.degrees != 0f) {
            val cover = frame.cover(w, h)
            canvas.rotate(frame.degrees, w / 2f, h / 2f)
            canvas.scale(cover, cover, w / 2f, h / 2f)
        }
        if (mirrored) canvas.scale(-1f, 1f, w / 2f, 0f)
    }

    override fun onDraw(canvas: Canvas) {
        val state = canvas.save()
        if (split) {
            side.bounds(fraction, width, height, clip)
            canvas.clipRect(clip[0], clip[1], clip[2], clip[3])
        }
        transform(canvas, width, height)
        super.onDraw(canvas)
        canvas.restoreToCount(state)
        if (split) {
            val edge = (if (side.horizontal) height else width) * fraction
            if (side.horizontal) canvas.drawLine(0f, edge, width.toFloat(), edge, divider)
            else canvas.drawLine(edge, 0f, edge, height.toFloat(), divider)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (drawable == null || width == 0 || height == 0) return false
        val action = event.actionMasked
        if (split) {
            if (action != MotionEvent.ACTION_CANCEL) {
                fraction = side.position(event.x, event.y, width, height)
                invalidate()
            }
            return true
        }
        if (locked) return false
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            span = -1f
            if (adjusting) {
                adjusting = false
                frame.settle()
                invalidate()
                changed.run()
            }
            return true
        }
        if (action == MotionEvent.ACTION_POINTER_UP) {
            span = -1f
            return true
        }
        var x = event.x
        var y = event.y
        var distance = 0f
        var angle = 0f
        if (event.pointerCount > 1) {
            val dx = event.getX(1) - x
            val dy = event.getY(1) - y
            angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            distance = hypot(dx, dy)
            x += dx / 2
            y += dy / 2
        }
        x /= width
        y /= height
        if (action == MotionEvent.ACTION_MOVE && span >= 0 && (distance > 0 || frame.scale > 1)) {
            if (!adjusting) {
                adjusting = true
                changed.run()
            }
            val minimum = 12 * resources.displayMetrics.density
            val stable = span >= minimum && distance >= minimum
            if (stable) frame.rotate(angle - previousAngle)
            frame.move(previousX, previousY, x, y, if (stable) distance / span else 1f)
            invalidate()
        }
        previousX = x
        previousY = y
        span = distance
        previousAngle = angle
        return true
    }
}
