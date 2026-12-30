package studio.omnilens.engine;

final class OverlayGeometry {
    enum Side {
        LEFT(false,false), RIGHT(false,true), TOP(true,false), BOTTOM(true,true);
        final boolean horizontal,reverse;
        Side(boolean horizontal,boolean reverse){this.horizontal=horizontal;this.reverse=reverse;}
        float position(float x,float y,int w,int h){
            return horizontal?fraction(y,h):fraction(x,w);
        }
        void bounds(float position,int w,int h,float[] rect){
            rect[0]=!horizontal&&reverse?w*position:0;
            rect[1]=horizontal&&reverse?h*position:0;
            rect[2]=!horizontal&&!reverse?w*position:w;
            rect[3]=horizontal&&!reverse?h*position:h;
        }
    }
    float scale=1,x,y,degrees;
    void rotate(float delta){
        degrees=(float)Math.IEEEremainder(degrees+delta,360);
    }
    void settle(){
        float quarter=90*Math.round(degrees/90);
        if(Math.abs(degrees-quarter)<=2)degrees=quarter;
    }
    // Inverse-rotated viewport corners must remain inside the reference.
    float cover(int width,int height){
        double radians=Math.toRadians(degrees);
        double aspect=Math.max(width/(double)height,height/(double)width);
        return (float)(Math.abs(Math.cos(radians))+aspect*Math.abs(Math.sin(radians)));
    }
    void reset(){scale=1;x=y=degrees=0;}
    void flip(){x=1-scale-x;degrees=-degrees;}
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
