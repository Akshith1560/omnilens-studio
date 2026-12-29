package studio.omnilens.engine;

public class AngleTargetTest {
    static float[] yaw(int angle){
        float c=(float)Math.cos(Math.toRadians(angle)),s=(float)Math.sin(Math.toRadians(angle));
        return new float[]{c,0,s,0,1,0,-s,0,c};
    }
    public static void main(String[] args){
        AngleTarget target=new AngleTarget();
        assert !target.aligned();
        float[] saved=yaw(0);
        target.pin(saved);
        saved[8]=-1;
        for(int i=-180;i<=180;i++){
            target.update(yaw(i));
            assert Math.abs(target.error-Math.abs(i))<.0001;
            assert Math.abs(target.up)<.0001;
            if(Math.abs(i)<180)assert Math.abs(target.right-i)<.0001;
            assert Double.isFinite(target.roll);
        }
        target.pin(yaw(179));
        target.update(yaw(-178));
        assert Math.abs(target.right-3)<.0001&&!target.aligned();
        target.update(yaw(-180));
        assert target.aligned();
        target.pin(yaw(0));
        target.update(new float[]{1,0,0,0,0,-1,0,1,0});
        assert target.up==-90&&!target.aligned();
        target.update(new float[]{0,-1,0,1,0,0,0,0,1});
        assert target.error==0&&target.roll==90&&!target.aligned();
        target.clear();
        assert !target.pinned()&&!target.aligned();
        System.out.println("Angle target passed: 361 headings, wrap, pitch, roll, saved orientation and clear");
    }
}
