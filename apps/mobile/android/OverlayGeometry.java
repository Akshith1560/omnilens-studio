package studio.omnilens.engine;

final class OverlayGeometry {
    static float fraction(float x,int width){
        return width<=0?.5f:Math.max(0f,Math.min(1f,x/width));
    }
    static int[] mirror(int[] pixels,int width){
        if(width<=0||pixels.length%width!=0)throw new IllegalArgumentException();
        int[] flipped=new int[pixels.length];
        for(int row=0;row<pixels.length;row+=width)
            for(int x=0;x<width;x++)flipped[row+x]=pixels[row+width-1-x];
        return flipped;
    }
}
