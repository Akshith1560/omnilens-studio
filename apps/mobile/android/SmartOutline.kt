package studio.omnilens.engine

import java.util.Arrays

/** Canny outline on bounded reference photos. Reuses the input ARGB array. */
object SmartOutline {
    const val INK=0xff65ffec.toInt()

    @JvmField val labels=arrayOf("Turquoise","White","Black","Yellow","Magenta","White with black border")
    private val colors=intArrayOf(INK,0xffffffff.toInt(),0xff000000.toInt(),0xffffdd00.toInt(),0xffff45c8.toInt(),0xffffffff.toInt())
    @JvmStatic fun paint(pixels: IntArray, width: Int, preset: Int){
        if(preset==0)return
        val color=colors[preset]
        if(preset==5){
            // Check the original turquoise only. Border pixels cannot seed a second pass.
            for(i in 0 until pixels.size){
                if(pixels[i]!=0)continue
                if((i%width!=0&&pixels[i-1]==INK)||(i%width!=width-1&&pixels[i+1]==INK)
                    ||(i>=width&&pixels[i-width]==INK)||(i+width<pixels.size&&pixels[i+width]==INK))
                    pixels[i]=0xff000000.toInt()
            }
        }
        for(i in 0 until pixels.size)if(pixels[i]==INK)pixels[i]=color
    }

    // Trace only transitions inside the image, avoiding a frame around cropped people.
    @JvmStatic fun silhouette(mask: IntArray, w: Int, h: Int): Int{
        if(w<1||h<1||w>1024||h>1024||mask.size!=w*h)
            throw IllegalArgumentException("Invalid mask dimensions")
        val person=BooleanArray(mask.size)
        for(i in 0 until mask.size)person[i]=(mask[i] ushr 24)>=128
        var count=0
        for(y in 0 until h)for(x in 0 until w){
            val i=y*w+x
            val edge=(x>0&&person[i]!=person[i-1])||(x+1<w&&person[i]!=person[i+1])
                ||(y>0&&person[i]!=person[i-w])||(y+1<h&&person[i]!=person[i+w])
            mask[i]=if(edge) INK else 0
            if(edge)count++
        }
        return count
    }

    @JvmStatic fun draw(pixels: IntArray, w: Int, h: Int): Int{
        if(w<1||h<1||w>1024||h>1024||pixels.size!=w*h)
            throw IllegalArgumentException("Invalid reference dimensions")
        val n=pixels.size
        val scratch=IntArray(n)
        for(i in 0 until n){
            val p=pixels[i]
            pixels[i]=((77*((p shr 16) and 255)+150*((p shr 8) and 255)+29*(p and 255)) shr 8)*(p ushr 24)/255
        }
        // Separable 3x3 Gaussian approximation.
        for(y in 0 until h)for(x in 1 until w-1){
            val i=y*w+x
            scratch[i]=pixels[i-1]+2*pixels[i]+pixels[i+1]
        }
        for(i in w until n-w)pixels[i]=(scratch[i-w]+2*scratch[i]+scratch[i+w]+8)/16
        Arrays.fill(scratch,0)
        val direction=ByteArray(n)
        for(y in 2 until h-2)for(x in 2 until w-2){
            val i=y*w+x; val a=i-w; val b=i+w
            val gx=pixels[a+1]-pixels[a-1]+2*(pixels[i+1]-pixels[i-1])+pixels[b+1]-pixels[b-1]
            val gy=pixels[b-1]-pixels[a-1]+2*(pixels[b]-pixels[a])+pixels[b+1]-pixels[a+1]
            val ax=Math.abs(gx); val ay=Math.abs(gy)
            scratch[i]=ax+ay
            direction[i]=(if(ay*1000<ax*414) 0 else if(ax*1000<ay*414) 1 else if(gx*gy>0) 2 else 3).toByte()
        }
        // Keep a single peak across the gradient, then trace connected weak edges.
        val offsets=intArrayOf(1,w,w+1,w-1)
        val queue=IntArray(n)
        var count=0
        Arrays.fill(pixels,0)
        for(i in 0 until n){
            val magnitude=scratch[i]; val step=offsets[direction[i].toInt()]
            if(magnitude<48||magnitude<=scratch[i-step]||magnitude<scratch[i+step])continue
            if(magnitude>=112){queue[count++]=i;pixels[i]=INK;}
            else pixels[i]=1
        }
        var k=0
        while(k<count){
            val center=queue[k++]
            for(row in -1..1) for(dx in -1..1){
                val j=center+row*w+dx
                if(pixels[j]==1){pixels[j]=INK;queue[count++]=j;}
            }
        }
        for(i in 0 until n)if(pixels[i]==1)pixels[i]=0
        return count
    }
}
