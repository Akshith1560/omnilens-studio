package studio.omnilens.engine;

import java.util.Arrays;

final class PreviewMeter {
    final int[][] bins=new int[3][64];
    int count,high,low,peak;

    // Opaque preview pixels only. Reuse the sample array for the warning layer.
    void measure(int[] pixels,int width,FrameWindow window){
        window.mask(pixels,width);
        for(int[] channel:bins)Arrays.fill(channel,0);
        count=high=low=peak=0;
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i];
            pixels[i]=0;
            if((p>>>24)==0)continue;
            count++;
            int r=(p>>>16)&255,g=(p>>>8)&255,b=p&255;
            bins[0][r>>2]++;bins[1][g>>2]++;bins[2][b>>2]++;
            int x=i%width,y=i/width;
            if(Math.max(r,Math.max(g,b))>=250){
                high++;
                if((x+y)%6<2)pixels[i]=0xe0ff9922;
            }else if(Math.max(r,Math.max(g,b))<=5){
                low++;
                if(x%4==0&&y%4==0)pixels[i]=0xff40eaff;
            }
        }
        for(int[] channel:bins)for(int n:channel)peak=Math.max(peak,n);
    }
}
