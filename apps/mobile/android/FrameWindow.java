package studio.omnilens.engine;

import java.util.Arrays;

final class FrameWindow {
    static final String[] LABELS={"Full preview","9:16","4:5","3:4","1:1","16:9"};
    private static final double[] RATIOS={0,9d/16,4d/5,3d/4,1,16d/9};
    final int preset;
    final float insetX,insetY;

    FrameWindow(int preset,int width,int height){
        this.preset=preset;
        double aspect=width/(double)height;
        double ratio=preset==0?aspect:RATIOS[preset];
        insetX=(float)(Math.max(0,1-ratio/aspect)/2);
        insetY=(float)(Math.max(0,1-aspect/ratio)/2);
    }

    // Use symmetric margins so horizontal mirroring preserves the scoring area.
    void mask(int[] pixels,int width){
        if(preset==0)return;
        int height=pixels.length/width;
        int dx=Math.round(width*insetX),dy=Math.round(height*insetY);
        Arrays.fill(pixels,0,dy*width,0);
        Arrays.fill(pixels,(height-dy)*width,pixels.length,0);
        if(dx==0)return;
        for(int i=dy*width;i<(height-dy)*width;i+=width){
            Arrays.fill(pixels,i,i+dx,0);
            Arrays.fill(pixels,i+width-dx,i+width,0);
        }
    }
}
