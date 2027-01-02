package studio.omnilens.engine

object JpegRotationTest {
    @JvmStatic fun main(args: Array<String>){
        val r=JpegRotation()
        var checks=0
        for (sensor in intArrayOf(0,90,180,270)){
            for (reading in 0 until 360){
                r.reset()
                r.update(reading)
                val angle=r.rear(sensor)
                check(angle>=0&&angle<360&&angle%90==0)
                val error=Math.abs((angle-sensor+360)%360-reading)
                check(Math.min(error,360-error)<=45)
                checks++
            }
        }
        r.reset()
        r.update(-1)
        check(r.rear(90)==90)
        r.update(359)
        r.update(46)
        check(r.rear(90)==90)
        r.update(50)
        check(r.rear(90)==180)
        r.update(41)
        check(r.rear(90)==180)
        r.update(40)
        check(r.rear(90)==90)
        r.update(311)
        check(r.rear(90)==90)
        r.update(310)
        check(r.rear(90)==0)
        r.update(-1)
        check(r.rear(90)==0)
        r.reset()
        check(r.rear(90)==90)
        println("JPEG rotation passed: "+checks+" angle pairs, wrap, hysteresis, flat and resume")
    }
}
