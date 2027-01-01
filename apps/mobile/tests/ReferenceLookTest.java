package studio.omnilens.engine;

import java.util.Arrays;
import java.util.Random;

public class ReferenceLookTest {
    public static void main(String[] args){
        int[] colors=new Random(21).ints(65536).map(v->v|0xff000000).toArray();
        double[] profile=ReferenceProfile.profile(colors);
        assert profile!=null;
        assert ReferenceProfile.profile(new int[]{0x00ffffff})==null;
        double[] white=ReferenceProfile.profile(new int[]{0xffffffff});
        assert Math.abs(white[0]-100)<.001&&Math.abs(white[1])<.001&&Math.abs(white[2])<.001;
        int[] result=colors.clone();
        new ReferenceLook(profile,profile).apply(result,100);
        assert Arrays.equals(result,colors);
        double[] neutral=ReferenceProfile.profile(new int[]{0xff808080});
        double[] warm=ReferenceProfile.profile(new int[]{0xffc08040});
        ReferenceLook cube=new ReferenceLook(neutral,warm);
        int[] gray={0x99808080,0xff808080};
        cube.apply(gray,0);
        assert gray[0]==0x99808080;
        cube.apply(gray,50);
        assert gray[0]==0x99a08060;
        gray[1]=0xff808080;
        cube.apply(gray,100);
        assert gray[1]==0xffc08040;
        assert (gray[0]>>>24)==0x99;
        int[] ramp=new int[256];
        for(int i=0;i<256;i++)ramp[i]=0xff000000|i*0x010101;
        ReferenceLook light=new ReferenceLook(neutral,white);
        light.apply(ramp,100);
        assert ramp[255]==0xffffffff;
        for(int i=1;i<256;i++)assert (ramp[i]&255)>=(ramp[i-1]&255);
        System.out.println("Color matching passed: 65,536 identity samples, D65, strength, target color, alpha and 256 ramp values");
    }
}
