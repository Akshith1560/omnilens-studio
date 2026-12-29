package studio.omnilens.engine;
public class AutoShutterTest {
    public static void main(String[] args){
        AutoShutter s=new AutoShutter();
        assert !s.update(0,100,100);
        s.arm(true);
        for(int i=0;i<=800;i+=200)assert !s.update(i,63,63);
        for(int i=1000;i<=1800;i+=200)assert !s.update(i,949,1000);
        for(int i=2000;i<=2400;i+=200)assert !s.update(i,95,100);
        assert !s.update(2599,95,100);
        assert s.update(2600,95,100);
        assert !s.armed();
        for(int i=2800;i<=3600;i+=200)assert !s.update(i,100,100);
        s.arm(true);
        assert !s.update(4000,100,100);
        assert !s.update(4600,100,100);
        assert !s.update(4800,100,100);
        s.reset();
        assert !s.update(5000,100,100);
        assert !s.update(5200,100,100);
        s.arm(false);
        assert !s.update(5400,100,100);
        assert !s.update(5600,100,100);
        System.out.println("Auto shutter threshold, hold, sparse edges, gaps, reset and cancellation passed");
    }
}
