package studio.omnilens.engine

object EditHistoryTest {
    private fun state(i: Int): EditHistory.State{
        return EditHistory.State(intArrayOf(i,50,0,0),2,80,60,1,doubleArrayOf(i.toDouble(),1.0,2.0,3.0,4.0,5.0))
    }
    @JvmStatic fun main(args: Array<String>){
        val defaults=intArrayOf(50,50,0,0)
        val zero=EditHistory.State(defaults,2,0,0,0,null)
        check(!zero.adjustsColor(defaults)&&zero.summary(defaults).isEmpty())
        val blur=EditHistory.State(defaults,0,100,0,2,null)
        check(!blur.adjustsColor(defaults)&&blur.summary(defaults).equals("Background blur"))
        check(state(5).adjustsColor(defaults))
        check(state(5).summary(defaults).equals("Adjustments • Match 60% • Glacier 80% • Cutout"))
        println("Edit summaries passed: zero strength, portrait only and combined edits")
        val history=EditHistory()
        history.start(state(0))
        check(!history.canUndo()&&!history.canRedo())
        for(i in 1..70)history.commit(state(i))
        for(i in 69 downTo 20)check(history.step(false).same(state(i)))
        check(!history.canUndo())
        history.commit(state(20))
        check(history.canRedo())
        check(history.step(true).same(state(21)))
        history.commit(state(85))
        check(!history.canRedo())
        check(history.step(false).same(state(21)))
        val values=intArrayOf(10,20,30,40)
        val look=doubleArrayOf(10.0,20.0,30.0,40.0,50.0,60.0)
        history.start(EditHistory.State(values,1,90,70,2,look))
        values[0]=0;look[0]=0.0
        check(history.current().reference!![0]==10.0&&history.current().sliders[0]==10)
        check(!history.canUndo()&&!history.canRedo())
        println("History passed: 50 undos, duplicate suppression, redo, branching, snapshot isolation and photo reset")
    }
}
