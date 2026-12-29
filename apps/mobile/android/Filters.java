package studio.omnilens.engine;

final class Filters {
    static final String[] names={"None","Golden hour","Glacier","Faded film","Noir","Rose","Forest","Cinematic","Sepia"};
    // Saturation, contrast, black offset and RGB tint.
    private static final float[][] looks={
        {1,1,0,0,0,0},{1.16f,1.04f,4,16,5,-18},{.88f,1.08f,0,-12,3,18},
        {.76f,.81f,10,7,3,-4},{0,1.32f,-6,0,0,0},{.92f,.94f,6,18,-5,8},
        {1.22f,1.12f,-4,-6,9,-8},{.82f,1.23f,-3,-8,5,11},{0,.96f,0,30,8,-20}
    };
    static int channel(float value){return Math.max(0,Math.min(255,Math.round(value)));}
    static void apply(int[] pixels,int index,int strength){
        if(index==0||strength==0)return;
        float[] t=looks[index];
        float mix=strength/100f;
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;
            float y=.2126f*r+.7152f*g+.0722f*b;
            float base=(y-128)*t[1]+128+t[2],s=t[0]*t[1];
            pixels[i]=(p&0xff000000)|channel(r+mix*(base+(r-y)*s+t[3]-r))<<16
                |channel(g+mix*(base+(g-y)*s+t[4]-g))<<8|channel(b+mix*(base+(b-y)*s+t[5]-b));
        }
    }
}
