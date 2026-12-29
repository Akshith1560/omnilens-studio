package studio.omnilens.engine;

import java.util.Arrays;

public class FrameWindowTest {
    public static void main(String[] args){
        double[] ratios={0,9d/16,4d/5,3d/4,1,16d/9};
        for(int[] size:new int[][]{{960,1280},{1080,1920},{1920,1080},{741,741}}){
            int w=size[0],h=size[1];
            for(int k=0;k<ratios.length;k++){
                FrameWindow frame=new FrameWindow(k,w,h);
                assert frame.insetX==0||frame.insetY==0;
                double aspect=w*(1-2*frame.insetX)/(h*(1-2*frame.insetY));
                assert Math.abs(aspect-(k==0?w/(double)h:ratios[k]))<1e-5;
                int[] pixels=new int[96*128];
                Arrays.fill(pixels,1);
                frame.mask(pixels,96);
                assert pixels[64*96+48]==1;
                assert Arrays.equals(pixels,OverlayGeometry.mirror(pixels,96));
                for(int i=0;i<pixels.length;i++)assert pixels[i]==pixels[pixels.length-1-i];
                if(k==0)assert Arrays.stream(pixels).sum()==pixels.length;
            }
        }
        int[] sample=new int[96*128];
        Arrays.fill(sample,1);
        new FrameWindow(4,960,1280).mask(sample,96);
        assert Arrays.stream(sample).sum()==96*96;
        assert sample[15*96+48]==0&&sample[16*96+48]==1;
        System.out.println("Frame guide passed: 24 layouts, symmetry, full preview and square boundaries");
    }
}
