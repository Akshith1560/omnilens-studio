package studio.omnilens.engine
object FramingCoachTest {
    @JvmStatic fun box(x:Int,y:Int): IntArray{
        val a=IntArray(96*128)
        for(i in 0 until 100)a[(y+i/10)*96+x+i%10]=1
        return a
    }
    @JvmStatic fun main(args: Array<String>){
        for(locale in arrayOf(null,java.util.Locale.US,java.util.Locale.UK,java.util.Locale.FRENCH))
            for(network in booleanArrayOf(true,false))for(missing in booleanArrayOf(true,false)){
                val eligible=(locale==java.util.Locale.US||locale==java.util.Locale.UK)&&!network&&!missing
                check(FramingRules.offlineEnglish(locale,network,missing)==eligible)
            }
        System.out.println("Offline voice selection passed: 16 locale, network and installation cases")

        val ref=box(40,60)
        val large=IntArray(ref.size); val wide=IntArray(ref.size)
        for(y in 55 until 75)for(x in 35 until 55){
            large[y*96+x]=1
            if(y>=60&&y<70)wide[y*96+x]=1
        }
        check(FramingRules.cue(ref,large,96).equals("Move back"))
        check(FramingRules.cue(large,ref,96).equals("Move closer"))
        check(FramingRules.cue(ref,wide,96).equals("Align outlines"))
        check(FramingRules.cue(large,box(60,60),96).equals("Pan right"))
        check(FramingRules.cue(ref,ref,96).equals("Hold steady"))
        check(FramingRules.cue(ref,box(55,60),96).equals("Pan right"))
        check(FramingRules.cue(ref,box(25,60),96).equals("Pan left"))
        check(FramingRules.cue(ref,box(40,45),96).equals("Tilt up"))
        check(FramingRules.cue(ref,box(40,75),96).equals("Tilt down"))
        check(FramingRules.cue(ref,box(42,60),96).equals("Align outlines"))
        check(FramingRules.cue(ref,IntArray(ref.size),96).isEmpty())
        val c=FramingCoach()
        check(!c.shouldSpeak("Pan left",0))
        check(!c.shouldSpeak("Pan left",399))
        check(c.shouldSpeak("Pan left",400))
        check(!c.shouldSpeak("Pan left",8399))
        check(c.shouldSpeak("Pan left",8400))
        check(!c.shouldSpeak("Tilt up",8500))
        check(!c.shouldSpeak("Tilt up",9000))
        check(c.shouldSpeak("Tilt up",10900))
        c.reset()
        check(!c.shouldSpeak("Tilt up",11000))
        check(!c.shouldSpeak("",13000))
        System.out.println("Framing: directions, scale, alignment, sparse edges, stability, pacing and reset passed")
    }
}
