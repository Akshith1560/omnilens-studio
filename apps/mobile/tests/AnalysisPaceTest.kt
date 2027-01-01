package studio.omnilens.engine

object AnalysisPaceTest {
    @JvmStatic fun main(args: Array<String>){
        val intervals=intArrayOf(200,66,100,250,1000,1000,1000,1000)
        for (thermal in -1..6){
            val interval=delay(thermal,true)
            check(interval==intervals[thermal+1])
            check(pause(thermal)==(thermal>=3))
            check(delay(thermal,false)>=200)
            if(pause(thermal))continue
            val shutter=AutoShutter()
            shutter.arm(true)
            var shots=0
            for(t in 0 until 2000 step interval){
                if(shutter.update(t.toLong(),98,100)){check(t>=600);shots++;}
            }
            check(shots==1)
        }
        check(pause(7))
        println("Analysis timing passed: unknown, seven thermal levels, future severe levels and single-shot pacing")
    }
}
