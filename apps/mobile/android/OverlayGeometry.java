package studio.omnilens.engine;

final class OverlayGeometry {
    float scale=1,x,y;
    void reset(){scale=1;x=y=0;}
    void flip(){x=1-scale-x;}
    // Normalized viewport coordinates. Keep the focal point under the fingers
    // unless doing so would reveal a blank edge.
    void move(float oldX,float oldY,float newX,float newY,float factor){
        float next=Math.max(1,Math.min(2,scale*factor));
        float ratio=next/scale;
        x=Math.max(1-next,Math.min(0,newX-(oldX-x)*ratio));
        y=Math.max(1-next,Math.min(0,newY-(oldY-y)*ratio));
        scale=next;
    }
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
