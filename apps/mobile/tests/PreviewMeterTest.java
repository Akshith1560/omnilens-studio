package studio.omnilens.engine;

import java.util.Arrays;

public class PreviewMeterTest {
    public static void main(String[] args){
        PreviewMeter m=new PreviewMeter();
        FrameWindow full=new FrameWindow(0,96,128);
        int[] p={0xfffa0020,0xff00fa20,0xff0000fa,0xfff9f9f9,0xff050505,0xff000006,0};
        m.measure(p,7,full);
        assert m.count==6&&m.high==3&&m.low==1;
        assert p[0]==0xe0ff9922&&p[4]==0xff40eaff;
        assert m.bins[0][62]==2&&m.bins[1][62]==2&&m.bins[2][8]==2;
        for(int[] bins:m.bins)assert Arrays.stream(bins).sum()==6;
        p=new int[96*128];
        Arrays.fill(p,0xffffffff);
        Arrays.fill(p,96*16,96*112,0xff000000);
        m.measure(p,96,new FrameWindow(4,96,128));
        assert m.count==96*96&&m.high==0&&m.low==m.count&&m.peak==m.count;
        assert p[0]==0&&p[96*16]==0xff40eaff;
        Arrays.fill(p,0);
        m.measure(p,96,full);
        assert m.count==0&&m.peak==0&&m.high==0&&m.low==0;
        for(int i=0;i<256;i++){
            Arrays.fill(p,0xff000000|i*0x010101);
            m.measure(p,96,full);
            assert m.count==p.length;
            assert m.high==(i>=250?p.length:0)&&m.low==(i<=5?p.length:0);
            for(int[] bins:m.bins)assert bins[i/4]==p.length;
        }
        System.out.println("Preview meter passed: 256 gray levels, RGB bins, warnings, crop and reset");
    }
}
