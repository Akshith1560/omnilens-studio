package studio.omnilens.engine

object ExposureStepsTest {
    @JvmStatic fun main(args: Array<String>){
        val second=Shutter.SECOND
        val all=ExposureSteps(32,102400,1,60*second,60*second)
        check(all.times.size==48)
        check(all.times.get(0)==125000L)
        check(all.times.get(47)==30*second)
        check(all.iso.get(0)==32&&all.iso.get(all.iso.size-1)==102400)
        var last=0L
        for (t in all.times){
            check(t>last)
            check(Shutter.duration(t,true)==t)
            check(Shutter.duration(t,false)==Math.min(t,second/15))
            check(Shutter.label(t).equals(if(t<second) "1/"+second/t+" s" else (t/second).toString()+" s"))
            last=t
        }
        val limited=ExposureSteps(71,777,1000000,10*second,second/2)
        check(limited.times.get(0)==1000000L)
        check(limited.times.get(limited.times.size-1)==second/2)
        var previous=0
        for (iso in limited.iso){check(iso>previous&&iso>=71&&iso<=777);previous=iso;}
        check(ExposureSteps(100,100,1,second,second).iso.size==1)
        check(ExposureSteps(0,100,1,second,second).times.isEmpty())
        check(ExposureSteps(100,800,1,100,second).times.isEmpty())
        check(ExposureSteps(100,800,second,second,second).times.isEmpty())
        println("Exposure passed: 48 shutter speeds, labels, ISO bounds, frame limits and preview cap")
    }
}
