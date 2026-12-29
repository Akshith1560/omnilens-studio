package studio.omnilens.engine;

public class ExposureStepsTest {
    public static void main(String[] args){
        long second=ExposureSteps.SECOND;
        ExposureSteps all=new ExposureSteps(32,102400,1,60*second,60*second);
        assert all.times.size()==48;
        assert all.times.get(0)==125000L;
        assert all.times.get(47)==30*second;
        assert all.iso.get(0)==32&&all.iso.get(all.iso.size()-1)==102400;
        long last=0;
        for(long t:all.times){
            assert t>last;
            assert ExposureSteps.duration(t,true)==t;
            assert ExposureSteps.duration(t,false)==Math.min(t,second/15);
            assert ExposureSteps.label(t).equals(t<second?"1/"+second/t+" s":t/second+" s");
            last=t;
        }
        ExposureSteps limited=new ExposureSteps(71,777,1000000,10*second,second/2);
        assert limited.times.get(0)==1000000L;
        assert limited.times.get(limited.times.size()-1)==second/2;
        int previous=0;
        for(int iso:limited.iso){assert iso>previous&&iso>=71&&iso<=777;previous=iso;}
        assert new ExposureSteps(100,100,1,second,second).iso.size()==1;
        assert new ExposureSteps(0,100,1,second,second).times.isEmpty();
        assert new ExposureSteps(100,800,1,100,second).times.isEmpty();
        assert new ExposureSteps(100,800,second,second,second).times.isEmpty();
        System.out.println("Exposure passed: 48 shutter speeds, labels, ISO bounds, frame limits and preview cap");
    }
}
