package studio.omnilens.engine
object ZoomTest {
    @JvmStatic fun main(args: Array<String>){
        check(limit(9f,8f)==2f)
        check(limit(1.5f,1.25f)==1.25f)
        check(limit(Float.NaN,2f)==1f)
        check(limit(2f,Float.NaN)==1f)
        check(limit(-1f,2f)==1f)
        check(java.util.Arrays.equals(presets(Float.NaN),floatArrayOf(1f)))
        check(java.util.Arrays.equals(presets(1.259f),floatArrayOf(1f,1.25f)))
        check(java.util.Arrays.equals(presets(1.5f),floatArrayOf(1f,1.5f)))
        check(java.util.Arrays.equals(presets(12f),floatArrayOf(1f,1.5f,2f)))
        for (i in 1000..3000){
            val cap=i/1000f; var previous=0f
            for(z in presets(cap)){
                check(z>previous&&z>=1&&z<=cap&&z<=2)
                previous=z
            }
            check(Math.min(cap,2f)-previous<.01001f)
        }
        println("Zoom presets passed: 2001 hardware limits and invalid capability fallback")
        var checks=0
        for(length in intArrayOf(1,1001,4032,8191))for (i in 0 until 1000){
            val z=limit(i/100f,8f)
            val inset=inset(length,z)
            check(inset>=0)
            check(length.toDouble()/(length-2*inset)<=z)
            checks++
        }
        println("Zoom checks passed: 5 boundaries and "+checks+" crop ratios")
    }
}
