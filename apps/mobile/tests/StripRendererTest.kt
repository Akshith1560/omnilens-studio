package studio.omnilens.engine

import java.util.Arrays
import java.util.Random

object StripRendererTest {
    private fun compare(w:Int,h:Int,filter:Int=3,detail:Int=85){
        val frame=Random(22).ints(w.toLong()*h).toArray()
        val expected=frame.clone()
        val src=ReferenceProfile.profile(frame)!!
        val look=ReferenceLook(src,doubleArrayOf(50.0,10.0,4.0,25.0,15.0,20.0))
        val state=EditHistory.State(intArrayOf(62,60,15,detail),filter,45,62,0,null)
        PreviewPixels.edit(expected,w,12*.06f,60/50f,15/100f,detail/100f)
        look.apply(expected,62)
        Filters.apply(expected,filter,45)
        StripRenderer.render(object : StripRenderer.Rows {
            private var input:IntArray?=null
            private var output:IntArray?=null
            override fun read(pixels:IntArray,y:Int,height:Int){val a=pixels; val n=height
                if(input==null)input=a
                check(input===a)
                System.arraycopy(frame,y*w,a,0,n*w);}
            override fun write(pixels:IntArray,offset:Int,y:Int,height:Int){val a=pixels; val n=height; val start=offset
                if(output==null)output=a
                check(output===a)
                check((input===output)==(detail==0))
                System.arraycopy(a,start,frame,y*w,n*w);}
        },w,h,state,look)
        check(Arrays.equals(expected,frame)) { "Strip mismatch at "+w+"x"+h }
    }
    @JvmStatic fun main(args: Array<String>){
        val original=Random(9).ints(320*180).toArray()
        val match=ReferenceLook(ReferenceProfile.profile(original)!!,doubleArrayOf(50.0,10.0,4.0,25.0,15.0,20.0))
        for (sharp in intArrayOf(0,65))for (look in arrayOf(null,match)){
            val old=EditHistory.State(intArrayOf(62,60,15,sharp),4,100,62,0,null)
            val base=IntArray(original.size); val expected=original.clone()
            StripRenderer.beforeFilter(original,base,base.size,320,old,look)
            PreviewPixels.edit(expected,320,12*.06f,60/50f,.15f,sharp/100f)
            if(look!=null)look.apply(expected,62)
            for (strength in intArrayOf(100,0,45)){
                val actual=base.clone(); val wanted=expected.clone()
                Filters.apply(actual,2,strength)
                Filters.apply(wanted,2,strength)
                check(Arrays.equals(actual,wanted))
            }
        }
        println("Filter replacement passed: 12 thumbnail cases with adjustments, sharpening and reference matching")
        check(StripRenderer.fits(4000,4000,200000000))
        check(!StripRenderer.fits(4001,4000,Long.MAX_VALUE))
        check(!StripRenderer.fits(4000,3000,64000000))
        check(!StripRenderer.fits(0,1,Long.MAX_VALUE))
        check(!StripRenderer.fits(Int.MAX_VALUE,Int.MAX_VALUE,Long.MAX_VALUE))
        check(StripRenderer.fitsExport(4000,3000,160000000,false))
        check(!StripRenderer.fitsExport(4000,3000,160000000,true))
        check(StripRenderer.fitsExport(4000,3000,240000000,true))
        check(!StripRenderer.fitsExport(4001,4000,Long.MAX_VALUE,true))
        val sample=intArrayOf(0x12345678,0,0x87654321.toInt())
        for (alpha in 0..255)for (channel in 0..255){
            sample[1]=(alpha shl 24) or (channel shl 16) or ((255-channel) shl 8) or 73
            StripRenderer.whiteMatte(sample,1,1)
            check(sample[0]==0x12345678&&sample[2]==0x87654321.toInt())
            check(sample[1] ushr 24==255)
            val f=alpha/255.0
            check((sample[1] shr 16 and 255)==Math.round(channel*f+255*(1-f)).toInt())
            check((sample[1] shr 8 and 255)==Math.round((255-channel)*f+255*(1-f)).toInt())
            check((sample[1] and 255)==Math.round(73*f+255*(1-f)).toInt())
        }
        println("JPEG white matte passed: 65,536 combinations, strip isolation and WebP memory gates")
        for (i in 9..12)compare(257,193,i)
        compare(4096,65)
        compare(4096,129,9,0)
        compare(4096,129,9,100)
        println("Buffer reuse passed: in-place and sharpened gradient, one-row tail")
        compare(1024,512)
        compare(1,256)
        compare(3840,2160)
        println("Strip rendering matched whole frames: 4096x65, 1024x512, 1x256, 3840x2160. Memory gates passed.")
    }
}
