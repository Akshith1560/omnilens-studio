package studio.omnilens.engine;

import java.util.Arrays;

/** Canny outline on bounded reference photos. Reuses the input ARGB array. */
final class SmartOutline {
    static final int INK=0xff65ffec;

    static final String[] labels={"Turquoise","White","Black","Yellow","Magenta","White with black border"};
    private static final int[] colors={INK,0xffffffff,0xff000000,0xffffdd00,0xffff45c8,0xffffffff};
    static void paint(int[] pixels,int width,int preset){
        if(preset==0)return;
        int color=colors[preset];
        if(preset==5){
            // Check the original turquoise only. Border pixels cannot seed a second pass.
            for(int i=0;i<pixels.length;i++){
                if(pixels[i]!=0)continue;
                if((i%width!=0&&pixels[i-1]==INK)||(i%width!=width-1&&pixels[i+1]==INK)
                    ||(i>=width&&pixels[i-width]==INK)||(i+width<pixels.length&&pixels[i+width]==INK))
                    pixels[i]=0xff000000;
            }
        }
        for(int i=0;i<pixels.length;i++)if(pixels[i]==INK)pixels[i]=color;
    }

    // Trace only transitions inside the image, avoiding a frame around cropped people.
    static int silhouette(int[] mask,int w,int h){
        if(w<1||h<1||w>1024||h>1024||mask.length!=w*h)
            throw new IllegalArgumentException("Invalid mask dimensions");
        boolean[] person=new boolean[mask.length];
        for(int i=0;i<mask.length;i++)person[i]=(mask[i]>>>24)>=128;
        int count=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int i=y*w+x;
            boolean edge=(x>0&&person[i]!=person[i-1])||(x+1<w&&person[i]!=person[i+1])
                ||(y>0&&person[i]!=person[i-w])||(y+1<h&&person[i]!=person[i+w]);
            mask[i]=edge?INK:0;
            if(edge)count++;
        }
        return count;
    }

    static int draw(int[] pixels,int w,int h){
        if(w<1||h<1||w>1024||h>1024||pixels.length!=w*h)
            throw new IllegalArgumentException("Invalid reference dimensions");
        int n=pixels.length;
        int[] scratch=new int[n];
        for(int i=0;i<n;i++){
            int p=pixels[i];
            pixels[i]=((77*((p>>16)&255)+150*((p>>8)&255)+29*(p&255))>>8)*(p>>>24)/255;
        }
        // Separable 3x3 Gaussian approximation.
        for(int y=0;y<h;y++)for(int x=1;x<w-1;x++){
            int i=y*w+x;
            scratch[i]=pixels[i-1]+2*pixels[i]+pixels[i+1];
        }
        for(int i=w;i<n-w;i++)pixels[i]=(scratch[i-w]+2*scratch[i]+scratch[i+w]+8)/16;
        Arrays.fill(scratch,0);
        byte[] direction=new byte[n];
        for(int y=2;y<h-2;y++)for(int x=2;x<w-2;x++){
            int i=y*w+x,a=i-w,b=i+w;
            int gx=pixels[a+1]-pixels[a-1]+2*(pixels[i+1]-pixels[i-1])+pixels[b+1]-pixels[b-1];
            int gy=pixels[b-1]-pixels[a-1]+2*(pixels[b]-pixels[a])+pixels[b+1]-pixels[a+1];
            int ax=Math.abs(gx),ay=Math.abs(gy);
            scratch[i]=ax+ay;
            direction[i]=(byte)(ay*1000<ax*414?0:ax*1000<ay*414?1:gx*gy>0?2:3);
        }
        // Keep a single peak across the gradient, then trace connected weak edges.
        int[] offsets={1,w,w+1,w-1},queue=new int[n];
        int count=0;
        Arrays.fill(pixels,0);
        for(int i=0;i<n;i++){
            int magnitude=scratch[i],step=offsets[direction[i]];
            if(magnitude<48||magnitude<=scratch[i-step]||magnitude<scratch[i+step])continue;
            if(magnitude>=112){queue[count++]=i;pixels[i]=INK;}
            else pixels[i]=1;
        }
        for(int k=0;k<count;k++){
            int center=queue[k];
            for(int dy=-w;dy<=w;dy+=w)for(int dx=-1;dx<=1;dx++){
                int j=center+dy+dx;
                if(pixels[j]==1){pixels[j]=INK;queue[count++]=j;}
            }
        }
        for(int i=0;i<n;i++)if(pixels[i]==1)pixels[i]=0;
        return count;
    }
}
