package studio.omnilens.engine

object EvRangeTest {
    @JvmStatic fun main(args: Array<String>){
        val thirds=EvRange(-20,20,1,3)
        check(thirds.min==-12&&thirds.max==12)
        check(thirds.progress(0)==12&&thirds.fromProgress(12)==0)
        val asymmetric=EvRange(-3,7,1,2)
        check(asymmetric.progress(0)==3&&asymmetric.fromProgress(10)==7)
        check(asymmetric.fromProgress(-1)==-3&&asymmetric.progress(9)==10)
        check(!EvRange(0,0,1,3).supported())
        check(!EvRange(-1,1,1,0).supported())
        check(!EvRange(-1,1,0,1).supported())
        check(!EvRange(1,5,1,2).supported())
        var checked=0
        for (low in -16..0)for (high in 0..16)
            for (n in 1..3)for (d in 1..6){
                val range=EvRange(low,high,n,d)
                check(range.fromProgress(range.progress(0))==0)
                for (p in 0..range.max-range.min){
                    val index=range.fromProgress(p)
                    check(range.progress(index)==p)
                    check(index>=low&&index<=high)
                    check(Math.abs(index*n)<=4*d)
                    checked++
                }
            }
        println("EV passed: "+checked+" positions, thirds, asymmetric limits, reset and missing support")
    }
}
