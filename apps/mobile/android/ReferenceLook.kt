package studio.omnilens.engine

private const val N = 17
private val linear = DoubleArray(256) {
    val c = it / 255.0
    if (c <= .04045) c / 12.92 else Math.pow((c + .055) / 1.055, 2.4)
}
private fun f(v: Double) = if (v > .00885645168) Math.cbrt(v) else (903.296296*v + 16)/116
private fun inv(v: Double) = if (v > 6.0/29) v*v*v else (116*v - 16)/903.296296
private fun rgb(v: Double) = 255 * maxOf(0.0, minOf(1.0,
    if (v <= .0031308) 12.92*v else 1.055*Math.pow(v, 1/2.4) - .055))

private fun lab(r: Double, g: Double, b: Double, out: DoubleArray) {
    val x = f((.4124564*r + .3575761*g + .1804375*b)/.95047)
    val y = f(.2126729*r + .7151522*g + .072175*b)
    val z = f((.0193339*r + .119192*g + .9503041*b)/1.08883)
    out[0] = 116*y - 16
    out[1] = 500*(x-y)
    out[2] = 200*(y-z)
}

object ReferenceProfile {
    @JvmStatic fun profile(pixels: IntArray): DoubleArray? {
        val sums = DoubleArray(6)
        val v = DoubleArray(3)
        var count = 0
        var i = 0
        val stride = maxOf(1, pixels.size / 32768)
        while (i < pixels.size) {
            val p = pixels[i]
            i += stride
            if ((p ushr 24) < 128) continue
            lab(linear[(p shr 16) and 255], linear[(p shr 8) and 255], linear[p and 255], v)
            for (k in 0..2) {
                sums[k] += v[k]
                sums[k+3] += v[k]*v[k]
            }
            count++
        }
        if (count == 0) return null
        for (k in 0..2) {
            sums[k] = sums[k] / count
            sums[k+3] = Math.sqrt(maxOf(0.0, sums[k+3]/count - sums[k]*sums[k]))
        }
        return sums
    }
}

/** D65 CIELAB transfer using a trilinearly interpolated sRGB displacement cube. */
class ReferenceLook(from: DoubleArray, to: DoubleArray) {
    private val delta = Array(3) { FloatArray(N*N*N) }

    init {
        val v = DoubleArray(3)
        val gain = DoubleArray(3) { k ->
            if (from[k+3] < 1) 1.0 else maxOf(.5, minOf(2.0, to[k+3]/from[k+3]))
        }
        for (b in 0 until N) for (g in 0 until N) for (r in 0 until N) {
            val index = r + N*(g + N*b)
            val red = minOf(255, r*16)
            val green = minOf(255, g*16)
            val blue = minOf(255, b*16)
            lab(linear[red], linear[green], linear[blue], v)
            for (k in 0..2) v[k] = to[k] + (v[k]-from[k])*gain[k]
            val fy = (v[0]+16)/116
            val x = .95047*inv(fy + v[1]/500)
            val y = inv(fy)
            val z = 1.08883*inv(fy - v[2]/200)
            delta[0][index] = (rgb(3.2404542*x - 1.5371385*y - .4985314*z) - red).toFloat()
            delta[1][index] = (rgb(-.969266*x + 1.8760108*y + .041556*z) - green).toFloat()
            delta[2][index] = (rgb(.0556434*x - .2040259*y + 1.0572252*z) - blue).toFloat()
        }
    }

    private fun weight(c: Int) = (c and 15) / (if (c >= 240) 15f else 16f)
    private fun plane(a: FloatArray, i: Int, u: Float, v: Float) =
        (a[i]*(1-u) + a[i+1]*u)*(1-v) + (a[i+N]*(1-u) + a[i+N+1]*u)*v

    fun apply(pixels: IntArray, percent: Int) = apply(pixels, percent, pixels.size)
    fun apply(pixels: IntArray, percent: Int, length: Int) {
        if (percent <= 0) return
        val mix = minOf(100, percent)/100f
        for (i in 0 until length) {
            val p = pixels[i]
            val r = (p shr 16) and 255
            val g = (p shr 8) and 255
            val b = p and 255
            val base = (r shr 4) + N*((g shr 4) + N*(b shr 4))
            val u = weight(r)
            val v = weight(g)
            val w = weight(b)
            var result = p and 0xff000000.toInt()
            for (k in 0..2) {
                val a = delta[k]
                val change = plane(a, base, u, v)*(1-w) + plane(a, base+N*N, u, v)*w
                val shift = 16 - 8*k
                result = result or (Filters.channel(((p shr shift) and 255) + mix*change) shl shift)
            }
            pixels[i] = result
        }
    }
}
