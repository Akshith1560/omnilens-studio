package studio.omnilens.engine

import java.util.Arrays

object SmartOutlineTest {
    private fun step(w:Int,h:Int,gray:Int): IntArray{
        val p=IntArray(w*h)
        for (y in 0 until h)Arrays.fill(p,y*w+w/2,(y+1)*w,0xff000000.toInt() or gray*0x010101)
        return p
    }
    @JvmStatic fun main(args: Array<String>){
        val cache=ReferenceMask<Any>()
        check(!cache.retarget(2,0))
        val failed=cache.start()
        val original=Any(); val next=Any()
        check(cache.get()==null&&!cache.accept(failed,null))
        check(!cache.retarget(4,1))
        val first=cache.start()
        for (i in 0 until 100)check(cache.retarget(if(i%2==0) 2 else 4,i%6))
        check(cache.style()==4&&cache.ink()==3)
        check(cache.accept(first,original))
        for (i in 0 until 6)check(cache.get()==original)
        cache.reset()
        check(cache.get()==null&&!cache.accept(first,original))
        val cancelled=cache.start()
        check(!cache.retarget(3,0))
        cache.cancel()
        val current=cache.start()
        check(!cache.accept(cancelled,original))
        check(cache.retarget(2,5))
        check(cache.accept(current,next))
        check(!cache.accept(current,original))
        check(!cache.accept(first,original)&&cache.get()==next)
        cache.reset()
        check(cache.get()==null)
        println("Reference mask passed: 100 pending switches, cancellation, duplicate delivery, reuse, null retry, replacement, stale reply and clear")
        for (preset in 0 until SmartOutline.labels.size){
            val lines=IntArray(15)
            lines[5]=SmartOutline.INK
            SmartOutline.paint(lines,5,preset)
            check((lines[5] ushr 24)==255)
            for (i in 0 until lines.size){
                if(i==5)continue
                val border=preset==5&&(i==0||i==6||i==10)
                check(lines[i]==(if(border) 0xff000000.toInt() else 0))
            }
            if(preset==5)check(lines[5]==0xffffffff.toInt())
        }
        println("Six outline presets passed, including border isolation at row edges")
        val mask=IntArray(1024*768)
        Arrays.fill(mask,0xff000000.toInt())
        check(SmartOutline.silhouette(mask,1024,768)==0)
        check(SmartOutline.silhouette(mask,1024,768)==0)
        for (y in 0 until 768)for (x in 0 until 1024)
            mask[y*1024+x]=if(x<512) 0x7fffffff else Int.MIN_VALUE
        check(SmartOutline.silhouette(mask,1024,768)==1536)
        for (i in 0 until mask.size)
            check(mask[i]==(if(i%1024==511||i%1024==512) SmartOutline.INK else 0))
        val row=intArrayOf(0,0,-1,-1)
        check(SmartOutline.silhouette(row,1,4)==2)
        check(Arrays.equals(row,intArrayOf(0,SmartOutline.INK,SmartOutline.INK,0)))
        println("Silhouette passed: solid, empty, threshold, cropped edges and vertical transitions")
        var p=step(1024,1024,255)
        check(SmartOutline.draw(p,1024,1024)==1020)
        for (y in 2 until 1022)check(p[y*1024+511]==SmartOutline.INK)
        for (pixel in p)check(pixel==0||pixel==SmartOutline.INK)
        p=step(100,80,24)
        check(SmartOutline.draw(p,100,80)==0)
        p=step(100,80,24)
        // An abrupt corner disconnects the faint segment after thinning.
        for (y in 0 until 20)Arrays.fill(p,y*100+50,(y+1)*100,0xffffffff.toInt())
        SmartOutline.draw(p,100,80)
        check(p[10*100+49]==SmartOutline.INK && p[70*100+49]==0)
        p=step(100,80,24)
        // A gradual contrast change keeps the gradient normal horizontal.
        for (y in 0 until 40)Arrays.fill(p,y*100+50,(y+1)*100,0xff000000.toInt() or (64-y)*0x010101)
        SmartOutline.draw(p,100,80)
        check(p[70*100+49]==SmartOutline.INK)
        p=IntArray(128*96)
        for (y in 0 until 96)for (x in 0 until 128)p[y*128+x]=if(x>y) -1 else 0xff000000.toInt()
        check(SmartOutline.draw(p,128,96)>85)
        p=IntArray(20*20)
        Arrays.fill(p,0x00ffffff)
        check(SmartOutline.draw(p,20,20)==0)
        check(SmartOutline.draw(IntArray(3),1,3)==0)
        try{SmartOutline.draw(IntArray(1025),1025,1);throw AssertionError();}
        catch(_:IllegalArgumentException){}
        println("Smart outline passed: 1024 square, thinning, weak edges, connectivity, diagonal, transparency and bounds")
    }
}
