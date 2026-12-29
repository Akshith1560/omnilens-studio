package studio.omnilens.engine;

/** Resample small guide images in absolute output coordinates across strip boundaries. */
final class PortraitStrip {
    static final class Map {
        final int[] pixels;
        final int w,h;
        Map(int[] pixels,int w,int h){
            if(w<1||h<1||pixels.length!=w*h)throw new IllegalArgumentException();
            this.pixels=pixels;this.w=w;this.h=h;
        }
        int sample(float u,float v,boolean alphaOnly){
            float x=Math.max(0,Math.min(w-1,u*w-.5f)),y=Math.max(0,Math.min(h-1,v*h-.5f));
            int i=(int)y*w+(int)x,j=(int)x==w-1?i:i+1,row=(int)y==h-1?0:w;
            float dx=x-(int)x,dy=y-(int)y;
            int result=0;
            for(int shift=24;shift>=0;shift-=8){
                float top=(pixels[i]>>>shift&255)*(1-dx)+(pixels[j]>>>shift&255)*dx;
                float bottom=(pixels[i+row]>>>shift&255)*(1-dx)+(pixels[j+row]>>>shift&255)*dx;
                int value=Math.round(top*(1-dy)+bottom*dy);
                if(alphaOnly)return value;
                result|=value<<shift;
            }
            return result;
        }
    }
    static int composite(int p,int mask,int mode,int background){
        int alpha=((p>>>24)*mask+127)/255;
        if(mode==1)return (alpha<<24)|(p&0xffffff);
        if(mode==3){
            int gray=Math.round(.213f*(p>>16&255)+.715f*(p>>8&255)+.072f*(p&255));
            background=(p&0xff000000)|gray*0x010101;
        }
        int front=alpha*255,back=(background>>>24)*(255-alpha),total=front+back;
        if(total==0)return 0;
        int result=((total+127)/255)<<24;
        for(int shift=0;shift<24;shift+=8){
            int c=((p>>shift&255)*front+(background>>shift&255)*back+total/2)/total;
            result|=c<<shift;
        }
        return result;
    }
    static void apply(StripRenderer.Rows image,int width,int height,int mode,Map mask,Map blur,boolean jpeg){
        int rows=Math.max(1,262144/width);
        int[] strip=new int[width*Math.min(height,rows)];
        for(int y=0;y<height;y+=rows){
            int count=Math.min(rows,height-y);
            image.read(strip,y,count);
            for(int j=0;j<count;j++){
                float v=(y+j+.5f)/height;
                for(int x=0;x<width;x++){
                    float u=(x+.5f)/width;
                    int i=j*width+x;
                    strip[i]=composite(strip[i],mask.sample(u,v,true),mode,
                        mode==2?blur.sample(u,v,false):0);
                }
            }
            if(jpeg)StripRenderer.whiteMatte(strip,0,count*width);
            image.write(strip,0,y,count);
        }
    }
}
