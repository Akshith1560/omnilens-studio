package studio.omnilens.engine;

public class JpegRotationTest {
    public static void main(String[] args){
        JpegRotation r=new JpegRotation();
        int checks=0;
        for(int sensor:new int[]{0,90,180,270}){
            for(int reading=0;reading<360;reading++){
                r.reset();
                r.update(reading);
                int angle=r.rear(sensor);
                assert angle>=0&&angle<360&&angle%90==0;
                int error=Math.abs((angle-sensor+360)%360-reading);
                assert Math.min(error,360-error)<=45;
                checks++;
            }
        }
        r.reset();
        r.update(-1);
        assert r.rear(90)==90;
        r.update(359);
        r.update(46);
        assert r.rear(90)==90;
        r.update(50);
        assert r.rear(90)==180;
        r.update(41);
        assert r.rear(90)==180;
        r.update(40);
        assert r.rear(90)==90;
        r.update(311);
        assert r.rear(90)==90;
        r.update(310);
        assert r.rear(90)==0;
        r.update(-1);
        assert r.rear(90)==0;
        r.reset();
        assert r.rear(90)==90;
        System.out.println("JPEG rotation passed: "+checks+" angle pairs, wrap, hysteresis, flat and resume");
    }
}
