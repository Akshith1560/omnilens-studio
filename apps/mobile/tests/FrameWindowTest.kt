package studio.omnilens.engine

import java.util.Arrays

object FrameWindowTest {
    @JvmStatic fun main(args: Array<String>){
        val ratios=doubleArrayOf(0.0,9.0/16,4.0/5,3.0/4,1.0,16.0/9)
        for (size in arrayOf(intArrayOf(960,1280),intArrayOf(1080,1920),intArrayOf(1920,1080),intArrayOf(741,741))){
            val w=size[0]; val h=size[1]
            for (k in 0 until ratios.size){
                val frame=FrameWindow(k,w,h)
                check(frame.insetX==0f||frame.insetY==0f)
                val aspect=w*(1-2*frame.insetX)/(h*(1-2*frame.insetY))
                check(Math.abs(aspect-(if(k==0) w.toDouble()/h else ratios[k]))<1e-5)
                val pixels=IntArray(96*128)
                Arrays.fill(pixels,1)
                frame.mask(pixels,96)
                check(pixels[64*96+48]==1)
                check(Arrays.equals(pixels,OverlayMath.mirror(pixels,96)))
                for (i in 0 until pixels.size)check(pixels[i]==pixels[pixels.size-1-i])
                if(k==0)check(Arrays.stream(pixels).sum()==pixels.size)
            }
        }
        val sample=IntArray(96*128)
        Arrays.fill(sample,1)
        FrameWindow(4,960,1280).mask(sample,96)
        check(Arrays.stream(sample).sum()==96*96)
        check(sample[15*96+48]==0&&sample[16*96+48]==1)
        println("Frame guide passed: 24 layouts, symmetry, full preview and square boundaries")
    }
}
