package studio.omnilens.engine;

final class Filters {
    // UI thread owns requests. One worker uses the thumbnail arrays at a time.
    static final class PreviewQueue {
        private int latest;
        private boolean busy;
        private volatile boolean closed;
        boolean cancelled(){return closed;}
        boolean request(int strength){
            if(closed)return false;
            latest=strength;
            if(busy)return false;
            busy=true;
            return true;
        }
        int latest(){return latest;}
        boolean finish(int rendered){
            busy=false;
            return !closed&&rendered==latest;
        }
        void close(){closed=true;}
    }
    static final String[] names={"None","Golden hour","Glacier","Faded film","Noir","Rose","Forest","Cinematic","Sepia","Cyanotype","Ember","Violet dusk","Silver print"};
    // Saturation, contrast, black offset and RGB tint.
    private static final float[][] looks={
        {1,1,0,0,0,0},{1.16f,1.04f,4,16,5,-18},{.88f,1.08f,0,-12,3,18},
        {.76f,.81f,10,7,3,-4},{0,1.32f,-6,0,0,0},{.92f,.94f,6,18,-5,8},
        {1.22f,1.12f,-4,-6,9,-8},{.82f,1.23f,-3,-8,5,11},{0,.96f,0,30,8,-20}
    };
    // Gradient maps at luminance 0, 128 and 255.
    private static final int[][] gradients={
        {0x031731,0x287e9b,0xe9fff9},
        {0x230c24,0xd95730,0xffedab},
        {0x141330,0x916ab9,0xffdecd},
        {0x101116,0x858585,0xfffcf3}
    };
    private static int mapped(int a,int b,int shift,float f,int original,float mix){
        int low=a>>shift&255,high=b>>shift&255;
        return channel(original+mix*(low+(high-low)*f-original));
    }
    static int channel(float value){return Math.max(0,Math.min(255,Math.round(value)));}
    static void thumbnail(int[] base,int[] output,int index,int selected,int strength){
        System.arraycopy(base,0,output,0,base.length);
        apply(output,index,index==selected?strength:100,base.length);
    }
    static void apply(int[] pixels,int index,int strength){
        apply(pixels,index,strength,pixels.length);
    }
    static void apply(int[] pixels,int index,int strength,int length){
        if(index==0||strength==0)return;
        if(index>=looks.length){
            int[] ramp=gradients[index-looks.length];
            for(int i=0;i<length;i++){
                int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;
                float y=(2126*r+7152*g+722*b)/10000f;
                int j=y<128?0:1;
                float f=j==0?y/128:(y-128)/127,mix=strength/100f;
                int a=ramp[j],z=ramp[j+1];
                pixels[i]=(p&0xff000000)|mapped(a,z,16,f,r,mix)<<16
                    |mapped(a,z,8,f,g,mix)<<8|mapped(a,z,0,f,b,mix);
            }
            return;
        }
        float[] t=looks[index];
        float mix=strength/100f;
        for(int i=0;i<length;i++){
            int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;
            float y=.2126f*r+.7152f*g+.0722f*b;
            float base=(y-128)*t[1]+128+t[2],s=t[0]*t[1];
            pixels[i]=(p&0xff000000)|channel(r+mix*(base+(r-y)*s+t[3]-r))<<16
                |channel(g+mix*(base+(g-y)*s+t[4]-g))<<8|channel(b+mix*(base+(b-y)*s+t[5]-b));
        }
    }
}
