package studio.omnilens.engine;

import java.util.Arrays;

public class FocusAssistTest {
    public static void main(String[] args){
        for(float limit:new float[]{.25f,5f,10.5f,100f}){
            float last=0;
            for(int i=0;i<=100;i++){
                float current=FocusAssist.distance(limit,i);
                assert current>=last&&current<=limit;
                last=current;
            }
            assert last==limit;
            assert FocusAssist.distance(limit,-1)==0;
            assert FocusAssist.distance(limit,101)==limit;
        }
        for(float bad:new float[]{0,-1,Float.NaN,Float.POSITIVE_INFINITY}){
            try{FocusAssist.distance(bad,50);throw new AssertionError();}
            catch(IllegalArgumentException expected){}
        }
        for(int k=1;k<4;k++){
            int[] image=new int[96*128],marks=image.clone();
            for(int i=0;i<image.length;i++)image[i]=i%96<48?0xff000000:0xffffffff;
            marks[96+47]=0xe0ff9922;
            FocusAssist.mark(image,marks,96,FocusAssist.COLORS[k]);
            assert marks[96+47]==0xe0ff9922;
            assert marks[96+48]==FocusAssist.COLORS[k];
            assert Arrays.stream(marks).filter(p->p!=0).count()==252;
            new FrameWindow(4,96,128).mask(marks,96);
            assert Arrays.stream(marks).filter(p->p!=0).count()==192;
            Arrays.fill(marks,0);
            for(int i=0;i<image.length;i++)image[i]=0xff000000|(i%96)*0x010101;
            FocusAssist.mark(image,marks,96,FocusAssist.COLORS[k]);
            assert Arrays.stream(marks).allMatch(p->p==0);
        }
        System.out.println("Focus passed: 404 slider positions, invalid limits, three colors, edges, gradient, warnings and mask");
    }
}
