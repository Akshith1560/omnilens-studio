package studio.omnilens.engine;

final class CodecProbe {
    static final int WIDTH=256,HEIGHT=129;
    static int[] pattern(){
        int[] pixels=new int[WIDTH*HEIGHT];
        for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){
            int alpha=y==0?255:x;
            pixels[y*WIDTH+x]=(alpha<<24)|(x<<16)|(y*255/(HEIGHT-1)<<8)|((x^y)&255);
        }
        return pixels;
    }
    static int differences(int[] expected,int[] decoded,int width,int height){
        if(width!=WIDTH||height!=HEIGHT||expected.length!=WIDTH*HEIGHT||decoded.length!=expected.length)
            throw new IllegalArgumentException("Unexpected decoded size");
        int count=0;
        for(int i=0;i<expected.length;i++){
            int a=expected[i],b=decoded[i];
            if(a!=b&&((a|b)>>>24)!=0)count++;
        }
        return count;
    }
}
