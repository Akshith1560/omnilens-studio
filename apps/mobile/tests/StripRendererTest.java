package studio.omnilens.engine;

import java.util.Arrays;
import java.util.Random;

public class StripRendererTest {
    static void compare(int w,int h){compare(w,h,3);}
    static void compare(int w,int h,int filter){compare(w,h,filter,85);}
    static void compare(int w,int h,int filter,int detail){
        int[] pixels=new Random(22).ints(w*h).toArray();
        int[] expected=pixels.clone();
        double[] src=ReferenceProfile.profile(pixels);
        ReferenceLook look=new ReferenceLook(src,new double[]{50,10,4,25,15,20});
        EditHistory.State state=new EditHistory.State(new int[]{62,60,15,detail},filter,45,62,0,null);
        PreviewPixels.edit(expected,w,12*.06f,60/50f,15/100f,detail/100f);
        look.apply(expected,62);
        Filters.apply(expected,filter,45);
        StripRenderer.render(new StripRenderer.Rows(){
            int[] input,output;
            public void read(int[] a,int y,int n){
                if(input==null)input=a;
                assert input==a;
                System.arraycopy(pixels,y*w,a,0,n*w);}
            public void write(int[] a,int start,int y,int n){
                if(output==null)output=a;
                assert output==a;
                assert (input==output)==(detail==0);
                System.arraycopy(a,start,pixels,y*w,n*w);}
        },w,h,state,look);
        assert Arrays.equals(expected,pixels):"Strip mismatch at "+w+"x"+h;
    }
    public static void main(String[] args){
        int[] original=new Random(9).ints(320*180).toArray();
        ReferenceLook match=new ReferenceLook(ReferenceProfile.profile(original),new double[]{50,10,4,25,15,20});
        for(int sharp:new int[]{0,65})for(ReferenceLook look:new ReferenceLook[]{null,match}){
            EditHistory.State old=new EditHistory.State(new int[]{62,60,15,sharp},4,100,62,0,null);
            int[] base=new int[original.length],expected=original.clone();
            StripRenderer.beforeFilter(original,base,base.length,320,old,look);
            PreviewPixels.edit(expected,320,12*.06f,60/50f,.15f,sharp/100f);
            if(look!=null)look.apply(expected,62);
            for(int strength:new int[]{100,0,45}){
                int[] actual=base.clone(),wanted=expected.clone();
                Filters.apply(actual,2,strength);
                Filters.apply(wanted,2,strength);
                assert Arrays.equals(actual,wanted);
            }
        }
        System.out.println("Filter replacement passed: 12 thumbnail cases with adjustments, sharpening and reference matching");
        assert StripRenderer.fits(4000,4000,200000000);
        assert !StripRenderer.fits(4001,4000,Long.MAX_VALUE);
        assert !StripRenderer.fits(4000,3000,64000000);
        assert !StripRenderer.fits(0,1,Long.MAX_VALUE);
        assert !StripRenderer.fits(Integer.MAX_VALUE,Integer.MAX_VALUE,Long.MAX_VALUE);
        assert StripRenderer.fitsExport(4000,3000,160000000,false);
        assert !StripRenderer.fitsExport(4000,3000,160000000,true);
        assert StripRenderer.fitsExport(4000,3000,240000000,true);
        assert !StripRenderer.fitsExport(4001,4000,Long.MAX_VALUE,true);
        int[] sample={0x12345678,0,0x87654321};
        for(int alpha=0;alpha<=255;alpha++)for(int channel=0;channel<=255;channel++){
            sample[1]=(alpha<<24)|(channel<<16)|((255-channel)<<8)|73;
            StripRenderer.whiteMatte(sample,1,1);
            assert sample[0]==0x12345678&&sample[2]==0x87654321;
            assert sample[1]>>>24==255;
            double f=alpha/255.;
            assert (sample[1]>>16&255)==Math.round(channel*f+255*(1-f));
            assert (sample[1]>>8&255)==Math.round((255-channel)*f+255*(1-f));
            assert (sample[1]&255)==Math.round(73*f+255*(1-f));
        }
        System.out.println("JPEG white matte passed: 65,536 combinations, strip isolation and WebP memory gates");
        for(int i=9;i<=12;i++)compare(257,193,i);
        compare(4096,65);
        compare(4096,129,9,0);
        compare(4096,129,9,100);
        System.out.println("Buffer reuse passed: in-place and sharpened gradient, one-row tail");
        compare(1024,512);
        compare(1,256);
        compare(3840,2160);
        System.out.println("Strip rendering matched whole frames: 4096x65, 1024x512, 1x256, 3840x2160. Memory gates passed.");
    }
}
