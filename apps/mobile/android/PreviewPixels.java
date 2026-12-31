package studio.omnilens.engine;

final class PreviewPixels {
    interface Decoder<T> { T decode(int limit) throws java.io.IOException; }
    static <T> T open(boolean reference,boolean constrained,Decoder<T> decoder) throws java.io.IOException {
        int limit=reference?320:(constrained?800:1600);
        try{return decoder.decode(limit);}
        catch(OutOfMemoryError exhausted){
            // Reopen once with at most one quarter of the initial pixel budget.
            return decoder.decode(limit/2);
        }
    }
    static float divider(float touch,float left,float right){
        return Math.max(left,Math.min(touch,right));
    }
    private static int channel(float x) {
        return Math.max(0,Math.min(255,Math.round(x)));
    }
    static void edit(int[] pixels,int width,float ev,float saturation,float film,float detail) {
        edit(detail==0?pixels:pixels.clone(),pixels,pixels.length,width,ev,saturation,film,detail);
    }
    static void edit(int[] src,int[] pixels,int length,int width,float ev,float saturation,float film,float detail){
        float gain=(float)Math.pow(2,ev/2.2);
        for(int i=0;i<length;i++){
            int p=src[i];
            float r=(p>>16)&255,g=(p>>8)&255,b=p&255;
            if(detail>0 && i>=width && i+width<length && i%width>0 && i%width<width-1){
                int l=src[i-1],h=src[i+1],u=src[i-width],d=src[i+width];
                r+=detail*(r-average(l,h,u,d,16));
                g+=detail*(g-average(l,h,u,d,8));
                b+=detail*(b-average(l,h,u,d,0));
            }
            float y=.2126f*r+.7152f*g+.0722f*b;
            r=channel(gain*(y+saturation*(r-y)));
            g=channel(gain*(y+saturation*(g-y)));
            b=channel(gain*(y+saturation*(b-y)));
            // Trilinear cross.cube corners in preview sRGB.
            pixels[i]=(p&0xff000000)|(channel(r*(1-.4f*film*b/255*(1-g/255)))<<16)
                |(channel(g*(1-.2f*film*r/255*(1-b/255)))<<8)|channel(b);
        }
    }
    private static float average(int a,int b,int c,int d,int shift){
        return (((a>>shift)&255)+((b>>shift)&255)+((c>>shift)&255)+((d>>shift)&255))*.25f;
    }
}
