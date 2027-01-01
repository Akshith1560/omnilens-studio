package studio.omnilens.engine;
public class AutoShutterTest {
    public static void main(String[] args){
        AutoShutter s=new AutoShutter();
        for(String cue:new String[]{"Hold steady","Pan left","Move closer"}){
            assert ShutterRules.guidance(cue,false,false,1000,0).equals(cue);
            assert ShutterRules.guidance(cue,true,true,1000,650).equals(cue);
            assert ShutterRules.guidance(cue,true,true,1000,649).equals("Waiting for angle sensor");
            assert ShutterRules.guidance(cue,true,false,1000,900).equals("Match the pinned angle");
            assert ShutterRules.guidance(cue,true,false,1000,0).equals("Waiting for angle sensor");
        }
        assert ShutterRules.guidance("",true,false,1000,0).equals("Need clearer outlines");
        System.out.println("Voice priorities passed: 16 framing, detail, sensor and angle cases");
        assert s.holdLabel().isEmpty();
        s.arm(true);
        assert s.holdLabel().contains("Match 95%");
        for(int i=0;i<600;i++){
            assert !s.update(1000+i,95,100);
            assert s.holdLabel().equals("Hold steady • "+i/6+"%");
        }
        assert s.update(1600,95,100)&&s.holdLabel().isEmpty();
        s.arm(true);
        assert !s.update(2000,100,100)&&!s.update(2300,100,100);
        assert !s.update(2651,100,100)&&s.holdLabel().endsWith(" 0%");
        assert !s.update(2700,94,100)&&s.holdLabel().contains("Match 95%");
        s.arm(false);
        System.out.println("Hold indicator passed: 600 time points, capture, gap, lost match and disarm");
        s.arm(true);
        for(int t=1000;t<=1800;t+=200)assert !s.updateFrame(t,63,64,false,false,0,"");
        assert s.holdLabel().contains("clearer outlines");
        assert !s.updateFrame(2000,100,100,true,false,2000,"Hold steady");
        assert s.holdLabel().contains("pinned angle");
        assert !s.updateFrame(2200,100,100,true,true,1800,"Hold steady");
        assert s.holdLabel().contains("angle sensor");
        for(int t=2400;t<3000;t+=200)assert !s.updateFrame(t,100,100,true,true,t,"Hold steady");
        assert !s.updateFrame(3000,63,64,true,true,3000,"");
        for(int t=3200;t<3800;t+=200)assert !s.updateFrame(t,100,100,true,true,t,"Hold steady");
        assert s.updateFrame(3800,100,100,true,true,3800,"Hold steady");
        System.out.println("Auto shot guidance passed: sparse 63/64 overlap, angle drift, stale sensor and fresh hold");
        long idle=s.frameToken();
        s.arm(false);
        assert !s.current(idle);
        s.arm(true);
        long beforeDialog=s.frameToken();
        assert s.current(beforeDialog);
        for(int t=1000;t<=1400;t+=200)assert !s.update(t,100,100);
        s.arm(false);
        assert !s.current(beforeDialog)&&!s.armed();
        long covered=s.frameToken();
        for(int t=1600;t<=2400;t+=200)assert !s.update(t,100,100);
        s.arm(true);
        assert !s.current(covered)&&!s.current(beforeDialog);
        for(int t=2600;t<3200;t+=200)assert !s.update(t,100,100);
        long fresh=s.frameToken();
        assert s.update(3200,100,100)&&!s.current(fresh);
        System.out.println("Shutter interruption passed: stale copies rejected, explicit re-arm and fresh 600 ms hold");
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
        assert ShutterRules.percent(949,1000)==94;
        assert ShutterRules.percent(950,1000)==95;
        assert ShutterRules.percent(0,0)==0;
        assert ShutterRules.fresh(1000,650);
        assert !ShutterRules.fresh(1000,649);
        assert !ShutterRules.fresh(1000,1001);
        assert !ShutterRules.fresh(100,0);
        for(int failure=0;failure<4;failure++){
            s.arm(true);
            for(int t=1000;t<1600;t+=200)assert !s.update(t,95,100,true,true,t);
            long stamp=failure==0?0:failure==1?1249:failure==2?1601:1600;
            assert !s.update(1600,95,100,true,failure!=3,stamp);
            assert s.armed();
            for(int t=1800;t<2400;t+=200)assert !s.update(t,95,100,true,true,t-50);
            assert s.update(2400,95,100,true,true,2350);
            assert !s.update(2600,100,100,true,true,2550);
        }
        assert s.acceptFrame(1000,1350);
        assert !s.acceptFrame(1000,999);
        for(boolean pinned:new boolean[]{false,true}){
            s.arm(true);
            for(int t=1000;t<1600;t+=200)assert !s.update(t,99,100,pinned,true,t);
            assert !s.acceptFrame(1249,1600);
            assert s.armed();
            for(int t=1600;t<2200;t+=200){
                assert s.acceptFrame(t-10,t);
                assert !s.update(t,99,100,pinned,true,t);
            }
            assert s.update(2200,99,100,pinned,true,2200);
            assert !s.armed();
        }
        System.out.println("Frame delivery passed: 350 ms boundary, clock reversal and renewed holds with and without pinned angle");
        System.out.println("Pinned shutter passed: missing, stale, future, off-angle, re-hold, single shot and score display");
        System.out.println("Auto shutter threshold, hold, sparse edges, gaps, reset and cancellation passed");
    }
}
