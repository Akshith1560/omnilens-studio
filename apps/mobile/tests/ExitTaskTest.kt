package studio.omnilens.engine

object ExitTaskTest {
    @JvmStatic fun main(args: Array<String>){
        for (task in ExitTask.values()){
            for (build in longArrayOf(50,51,Long.MAX_VALUE)){
                val tagged=task.summary(build)
                check(tagged.size<=128)
                check(ExitTask.describe(tagged).equals(task.label+" (build "+build+")"))
            }
            check(ExitTask.describe(task.summary(0)).equals(task.label))
            val token=task.summary()
            check(token.size<=128)
            check(ExitTask.describe(token).equals(task.label))
            token[0]=0
            check(ExitTask.describe(token).isEmpty())
            check(ExitTask.describe(task.summary()).equals(task.label))
        }
        for (invalid in arrayOf("0/PHOTO","-1/PHOTO","50/UNKNOWN","50/PHOTO/url","9999999999999999999/PHOTO","50/private.jpg"))
            check(ExitTask.describe(("omnilens-v2/"+invalid).toByteArray()).isEmpty())
        check(ExitTask.describe(ByteArray(129)).isEmpty())
        check(ExitTask.memory(0).isEmpty()&&ExitTask.memory(-1).isEmpty())
        check(ExitTask.memory(512).endsWith("<1 MiB"))
        check(ExitTask.memory(2048).endsWith("2 MiB"))
        println("Exit history passed: legacy and versioned tasks, invalid summaries and memory units")
        check(ExitTask.describe(null).isEmpty())
        check(ExitTask.describe("content://gallery/private.jpg".toByteArray()).isEmpty())
        val empty=ExitTask.report(0,28,"History unavailable",null)
        check(empty.equals("OmniLens Studio • Android API 28\n\nRecent app exits\nHistory unavailable"))
        val report=ExitTask.report(64,35,"Native crash","No result recorded")
        check(report.contains("Android API 35 • Installed build 64"))
        check(report.endsWith("Recent app exits\nNative crash\n\nLast 4K attempt\nNo result recorded"))
        println("Diagnostic text passed: missing history, build metadata and interrupted 4K attempt")
        check(ExitTask.editor(1)==ExitTask.PHOTO)
        check(ExitTask.editor(3)==ExitTask.CAMERA)
        check(ExitTask.editor(4)==ExitTask.COLOR)
        for (i in 10..12)check(ExitTask.editor(i)==ExitTask.EXPORT)
        println("Exit task labels passed: six bounded tokens, unknown data ignored, editor routing")
    }
}
