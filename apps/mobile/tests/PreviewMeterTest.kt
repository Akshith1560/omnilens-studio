package studio.omnilens.engine

import java.util.Arrays

object PreviewMeterTest {
    @JvmStatic fun main(args: Array<String>){
        val m=PreviewMeter()
        val full=FrameWindow(0,96,128)
        var p=intArrayOf(0xfffa0020.toInt(),0xff00fa20.toInt(),0xff0000fa.toInt(),0xfff9f9f9.toInt(),0xff050505.toInt(),0xff000006.toInt(),0)
        m.measure(p,7,full)
        check(m.count==6&&m.high==3&&m.low==1)
        check(p[0]==0xe0ff9922.toInt()&&p[4]==0xff40eaff.toInt())
        check(m.bins[0][62]==2&&m.bins[1][62]==2&&m.bins[2][8]==2)
        for (bins in m.bins)check(Arrays.stream(bins).sum()==6)
        p=IntArray(96*128)
        Arrays.fill(p,0xffffffff.toInt())
        Arrays.fill(p,96*16,96*112,0xff000000.toInt())
        m.measure(p,96,FrameWindow(4,96,128))
        check(m.count==96*96&&m.high==0&&m.low==m.count&&m.peak==m.count)
        check(p[0]==0&&p[96*16]==0xff40eaff.toInt())
        Arrays.fill(p,0)
        m.measure(p,96,full)
        check(m.count==0&&m.peak==0&&m.high==0&&m.low==0)
        for (i in 0 until 256){
            Arrays.fill(p,0xff000000.toInt() or (i*0x010101))
            m.measure(p,96,full)
            check(m.count==p.size)
            check(m.high==(if(i>=250) p.size else 0)&&m.low==(if(i<=5) p.size else 0))
            for (bins in m.bins)check(bins[i/4]==p.size)
        }
        println("Preview meter passed: 256 gray levels, RGB bins, warnings, crop and reset")
    }
}
