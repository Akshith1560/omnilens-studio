package studio.omnilens.engine

import android.content.Context
import android.graphics.*
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.tensorflow.lite.Interpreter

object Portrait {
    private const val SIDE = 256
    private const val COUNT = SIDE * SIDE

    private fun buffer(bytes: Int): ByteBuffer =
        ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())

    @JvmStatic @Throws(IOException::class)
    fun mask(context: Context, original: Bitmap): Bitmap {
        val model = context.assets.open("selfie.tflite").use { it.readBytes() }
        val weights = buffer(model.size).apply { put(model); rewind() }
        val pixels = IntArray(COUNT)
        val small = Bitmap.createScaledBitmap(original, SIDE, SIDE, true)
        small.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE)

        val input = buffer(COUNT * 12)
        val output = buffer(COUNT * 4)
        for (pixel in pixels) {
            input.putFloat(Color.red(pixel) / 255f)
            input.putFloat(Color.green(pixel) / 255f)
            input.putFloat(Color.blue(pixel) / 255f)
        }
        input.rewind()
        Interpreter(weights, Interpreter.Options().setNumThreads(2)).use {
            it.run(input, output)
        }
        output.rewind()
        var high = 0
        for (i in pixels.indices) {
            val alpha = Math.round(output.float * 255).coerceIn(0, 255)
            pixels[i] = alpha shl 24
            high = maxOf(high, alpha)
        }
        if (high < 100) throw IOException("No portrait found")
        return Bitmap.createBitmap(pixels, SIDE, SIDE, Bitmap.Config.ARGB_8888)
    }

    @JvmStatic fun apply(src: Bitmap, mask: Bitmap, mode: Int): Bitmap {
        val w = src.width
        val h = src.height
        val bounds = Rect(0, 0, w, h)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val fg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val foreground = Canvas(fg)
        foreground.drawBitmap(src, 0f, 0f, null)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        foreground.drawBitmap(mask, null, bounds, paint)
        if (mode == 1) return fg

        val bg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val target = Canvas(bg)
        paint.xfermode = null
        if (mode == 2) {
            val tiny = Bitmap.createScaledBitmap(src, maxOf(1, w / 32), maxOf(1, h / 32), true)
            target.drawBitmap(tiny, null, bounds, paint)
        } else {
            val gray = ColorMatrix().apply { setSaturation(0f) }
            paint.colorFilter = ColorMatrixColorFilter(gray)
            target.drawBitmap(src, 0f, 0f, paint)
        }
        target.drawBitmap(fg, 0f, 0f, null)
        return bg
    }
}
