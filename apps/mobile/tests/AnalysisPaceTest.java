package studio.omnilens.engine;

public class AnalysisPaceTest {
    public static void main(String[] args){
        int[] intervals={200,66,100,250,1000,1000,1000,1000};
        for(int thermal=-1;thermal<=6;thermal++){
            int interval=AnalysisPace.delay(thermal,true);
            assert interval==intervals[thermal+1];
            assert AnalysisPace.pause(thermal)==(thermal>=3);
            assert AnalysisPace.delay(thermal,false)>=200;
            if(AnalysisPace.pause(thermal))continue;
            AutoShutter shutter=new AutoShutter();
            shutter.arm(true);
            int shots=0;
            for(int t=0;t<2000;t+=interval){
                if(shutter.update(t,98,100)){assert t>=600;shots++;}
            }
            assert shots==1;
        }
        assert AnalysisPace.pause(7);
        System.out.println("Analysis timing passed: unknown, seven thermal levels, future severe levels and single-shot pacing");
    }
}
