package studio.omnilens.engine;

public class EvRangeTest {
    public static void main(String[] args){
        EvRange thirds=new EvRange(-20,20,1,3);
        assert thirds.min==-12&&thirds.max==12;
        assert thirds.progress(0)==12&&thirds.fromProgress(12)==0;
        EvRange asymmetric=new EvRange(-3,7,1,2);
        assert asymmetric.progress(0)==3&&asymmetric.fromProgress(10)==7;
        assert asymmetric.fromProgress(-1)==-3&&asymmetric.progress(9)==10;
        assert !new EvRange(0,0,1,3).supported();
        assert !new EvRange(-1,1,1,0).supported();
        assert !new EvRange(-1,1,0,1).supported();
        assert !new EvRange(1,5,1,2).supported();
        int checked=0;
        for(int low=-16;low<=0;low++)for(int high=0;high<=16;high++)
            for(int n=1;n<=3;n++)for(int d=1;d<=6;d++){
                EvRange range=new EvRange(low,high,n,d);
                assert range.fromProgress(range.progress(0))==0;
                for(int p=0;p<=range.max-range.min;p++){
                    int index=range.fromProgress(p);
                    assert range.progress(index)==p;
                    assert index>=low&&index<=high;
                    assert Math.abs(index*n)<=4*d;
                    checked++;
                }
            }
        System.out.println("EV passed: "+checked+" positions, thirds, asymmetric limits, reset and missing support");
    }
}
