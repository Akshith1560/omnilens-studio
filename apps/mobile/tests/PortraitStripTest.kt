package studio.omnilens.engine

import java.util.Arrays

object PortraitStripTest {
    @JvmStatic fun main(args: Array<String>){
        val width=1600; val height=1600
        val sample=java.util.Random(51).ints(width.toLong()*height).toArray()
        val expectedFrame=sample.clone()
        val state=EditHistory.State(intArrayOf(65,75,20,80),9,60,0,3,null)
        PreviewPixels.edit(expectedFrame,width,15*.06f,1.5f,.2f,.8f)
        Filters.apply(expectedFrame,9,60)
        val peak=intArrayOf(0)
        val preview=object : StripRenderer.Rows {
            override fun read(pixels:IntArray,y:Int,height:Int){val a=pixels; val n=height
                peak[0]=Math.max(peak[0],a.size)
                System.arraycopy(sample,y*width,a,0,n*width)
            }
            override fun write(pixels:IntArray,offset:Int,y:Int,height:Int){val a=pixels; val n=height; val start=offset;System.arraycopy(a,start,sample,y*width,n*width);}
        }
        StripRenderer.render(preview,width,height,state,null)
        PortraitStrip.apply(preview,width,height,3,PortraitStrip.Map(intArrayOf(0x80000000.toInt()),1,1),null,false)
        for (i in 0 until sample.size)check(sample[i]==PortraitStrip.composite(expectedFrame[i],128,3,0))
        check(peak[0]<=262144+2*width)
        println("1600 square filtered portrait matched whole frame, largest row buffer in pixels: "+peak[0])
        val red=0xffff0000.toInt(); val blue=0xff0000ff.toInt()
        check(PortraitStrip.composite(red,0,1,0) ushr 24==0)
        check(PortraitStrip.composite(0x80ff0000.toInt(),128,1,0)==0x40ff0000)
        check(PortraitStrip.composite(red,128,2,blue)==0xff80007f.toInt())
        check(PortraitStrip.composite(red,0,3,0)==0xff363636.toInt())
        check(PortraitStrip.composite(red,255,3,0)==red)
        val w=1024; val h=513
        val data=IntArray(w*h)
        val mask=PortraitStrip.Map(intArrayOf(0,0xff000000.toInt()),1,2)
        val blur=PortraitStrip.Map(intArrayOf(blue),1,1)
        val rows=object : StripRenderer.Rows {
            override fun read(pixels:IntArray,y:Int,height:Int){val a=pixels; val n=height;System.arraycopy(data,y*w,a,0,n*w);}
            override fun write(pixels:IntArray,offset:Int,y:Int,height:Int){val a=pixels; val n=height; val start=offset;System.arraycopy(a,start,data,y*w,n*w);}
        }
        for (mode in 1..3)for (jpeg in booleanArrayOf(false,true)){
            Arrays.fill(data,red)
            PortraitStrip.apply(rows,w,h,mode,mask,blur,jpeg)
            for (y in 0 until h){
                val alpha=Math.round((2*(y+.5)/h-.5).coerceIn(0.0,1.0)*255).toInt()
                var expected=PortraitStrip.composite(red,alpha,mode,blue)
                if(jpeg&&mode==1)expected=red or (255-alpha)*257
                for (x in 0 until w)check(data[y*w+x]==expected) { "mode "+mode+" row "+y }
            }
        }
        println("Portrait strips passed: cutout, blur, color pop, partial alpha, white backing, 3,151,872 output pixels")
    }
}
