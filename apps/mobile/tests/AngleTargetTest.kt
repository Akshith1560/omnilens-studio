package studio.omnilens.engine

object AngleTargetTest {
    private fun yaw(angle: Int): FloatArray{
        val radians=Math.toRadians(angle.toDouble())
        val c=Math.cos(radians).toFloat()
        val s=Math.sin(radians).toFloat()
        return floatArrayOf(c,0f,s,0f,1f,0f,-s,0f,c)
    }
    @JvmStatic fun main(args: Array<String>){
        val target=AngleTarget()
        check(!target.aligned())
        val saved=yaw(0)
        target.pin(saved)
        saved[8]=-1f
        for (i in -180..180){
            target.update(yaw(i))
            check(Math.abs(target.error-Math.abs(i))<.0001)
            check(Math.abs(target.up)<.0001)
            if(Math.abs(i)<180)check(Math.abs(target.right-i)<.0001)
            check(java.lang.Double.isFinite(target.roll))
        }
        target.pin(yaw(179))
        target.update(yaw(-178))
        check(Math.abs(target.right-3)<.0001&&!target.aligned())
        target.update(yaw(-180))
        check(target.aligned())
        target.pin(yaw(0))
        target.update(floatArrayOf(1f,0f,0f,0f,0f,-1f,0f,1f,0f))
        check(target.up==-90.0&&!target.aligned())
        target.update(floatArrayOf(0f,-1f,0f,1f,0f,0f,0f,0f,1f))
        check(target.error==0.0&&target.roll==90.0&&!target.aligned())
        target.clear()
        check(!target.pinned()&&!target.aligned())
        println("Angle target passed: 361 headings, wrap, pitch, roll, saved orientation and clear")
    }
}
