package studio.omnilens.engine

import android.content.Context
import android.graphics.*
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter

object Portrait {
    class InvalidModel : IOException()
    class NoSubject : IOException()
    private const val SIDE = 256
    private fun buffer(bytes: Int) = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())

    fun mask(context: Context, original: Bitmap): Bitmap {
        val model = context.assets.open("selfie.tflite").use { it.readBytes() }
        val weights = buffer(model.size)
        weights.put(model).rewind()
        val count = SIDE * SIDE
        val rgb = IntArray(count)
        val small = Bitmap.createScaledBitmap(original, SIDE, SIDE, true)
        small.getPixels(rgb, 0, SIDE, 0, 0, SIDE, SIDE)
        val input = buffer(count * 12)
        val output = buffer(count * 4)
        for (color in rgb) {
            input.putFloat(Color.red(color) / 255f)
                .putFloat(Color.green(color) / 255f)
                .putFloat(Color.blue(color) / 255f)
        }
        input.rewind()
        Interpreter(weights, Interpreter.Options().setNumThreads(2)).use { engine ->
            if (engine.inputTensorCount != 1 || engine.outputTensorCount != 1) throw InvalidModel()
            val source = engine.getInputTensor(0)
            val result = engine.getOutputTensor(0)
            if (source.dataType() != DataType.FLOAT32 || result.dataType() != DataType.FLOAT32 ||
                !NativeFailure.validTensor(source.shape(), 3) || !NativeFailure.validTensor(result.shape(), 1))
                throw InvalidModel()
            engine.run(input, output)
        }
        output.rewind()
        var high = 0
        for (i in rgb.indices) {
            val alpha = NativeFailure.maskAlpha(output.float)
            if (alpha < 0) throw InvalidModel()
            rgb[i] = alpha shl 24
            high = maxOf(high, alpha)
        }
        if (high < 100) throw NoSubject()
        return Bitmap.createBitmap(rgb, SIDE, SIDE, Bitmap.Config.ARGB_8888)
    }

    @JvmStatic fun apply(src: Bitmap, mask: Bitmap, mode: Int): Bitmap {
        val w = src.width
        val h = src.height
        val bounds = Rect(0, 0, w, h)
        val foreground = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(foreground)
        canvas.drawBitmap(src, 0f, 0f, null)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        canvas.drawBitmap(mask, null, bounds, paint)
        if (mode == 1) return foreground
        val background = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val target = Canvas(background)
        paint.xfermode = null
        if (mode == 2) {
            val tiny = Bitmap.createScaledBitmap(src, maxOf(1, w / 32), maxOf(1, h / 32), true)
            target.drawBitmap(tiny, null, bounds, paint)
        } else {
            val gray = ColorMatrix().also { it.setSaturation(0f) }
            paint.colorFilter = ColorMatrixColorFilter(gray)
            target.drawBitmap(src, 0f, 0f, paint)
        }
        target.drawBitmap(foreground, 0f, 0f, null)
        return background
    }
}
