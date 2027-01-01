package studio.omnilens.engine

object CaptureWaitTest {
    @JvmStatic fun main(args: Array<String>){
        val wait=CaptureWait()
        check(wait.timeoutMs(0)==15000L)
        check(wait.timeoutMs(-1)==15000L)
        check(wait.timeoutMs(125000000)==15125L)
        check(wait.timeoutMs(30000000000L)==45000L)
        check(!wait.waiting()&&!wait.owns(0)&&!wait.finish())
        var old=0L
        for (i in 0 until 1000){
            val token=wait.begin()
            check(wait.waiting()&&wait.owns(token)&&!wait.owns(old))
            try{wait.begin();throw AssertionError("Overlapping request accepted");}
            catch (_: IllegalStateException){}
            check(wait.owns(token))
            check(wait.finish())
            check(!wait.owns(token)&&!wait.finish())
            old=token
        }
        println("Capture wait passed: 1000 request cycles, stale callbacks, duplicate completion and 15–45 s deadlines")
    }
}
