package studio.omnilens.engine;

import java.util.Arrays;
import java.util.Random;

public class StripRendererTest {
    static void compare(int w,int h){
        int[] pixels=new Random(22).ints(w*h).toArray();
        int[] expected=pixels.clone();
        double[] src=ReferenceLook.profile(pixels);
        ReferenceLook look=new ReferenceLook(src,new double[]{50,10,4,25,15,20});
        EditHistory.State state=new EditHistory.State(new int[]{62,60,15,85},3,45,62,0,null);
        PreviewPixels.edit(expected,w,12*.06f,60/50f,15/100f,85/100f);
        look.apply(expected,62);
        Filters.apply(expected,3,45);
        StripRenderer.render(new StripRenderer.Rows(){
            public void read(int[] a,int y,int n){System.arraycopy(pixels,y*w,a,0,n*w);}
            public void write(int[] a,int start,int y,int n){System.arraycopy(a,start,pixels,y*w,n*w);}
        },w,h,state,look);
        assert Arrays.equals(expected,pixels):"Strip mismatch at "+w+"x"+h;
    }
    public static void main(String[] args){
        assert StripRenderer.fits(4000,4000,200000000);
        assert !StripRenderer.fits(4001,4000,Long.MAX_VALUE);
        assert !StripRenderer.fits(4000,3000,64000000);
        assert !StripRenderer.fits(0,1,Long.MAX_VALUE);
        assert !StripRenderer.fits(Integer.MAX_VALUE,Integer.MAX_VALUE,Long.MAX_VALUE);
        compare(4096,65);
        compare(1024,512);
        compare(1,256);
        compare(3840,2160);
        System.out.println("Strip rendering matched whole frames: 4096x65, 1024x512, 1x256, 3840x2160. Memory gates passed.");
    }
}
