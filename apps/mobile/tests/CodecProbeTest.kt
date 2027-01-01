package studio.omnilens.engine

object CodecProbeTest {
    @JvmStatic fun main(args: Array<String>){
        val input=CodecProbe.pattern(); val output=input.clone()
        val w=CodecProbe.WIDTH; val h=CodecProbe.HEIGHT
        for (i in 0 until 256)check(input[w+i] ushr 24==i)
        check(CodecProbe.differences(input,output,w,h)==0)
        output[w]=output[w] xor 0xffffff
        check(CodecProbe.differences(input,output,w,h)==0)
        output[w]=output[w] xor 0x01000000
        output[0]=output[0] xor 1
        output[w+128]=output[w+128] xor 0x100
        check(CodecProbe.differences(input,output,w,h)==3)
        try{CodecProbe.differences(input,output,h,w);throw AssertionError();}
        catch (_: IllegalArgumentException){}
        println("Codec comparator passed: 256 alpha values, hidden RGB, visible differences and dimensions")
    }
}
