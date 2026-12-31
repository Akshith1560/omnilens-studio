package studio.omnilens.engine;

/** D65 CIELAB moments and a trilinearly interpolated sRGB displacement cube. */
final class ReferenceLook {
    private static final int N=17;
    private static final double[] LINEAR=new double[256];
    static {
        for(int i=0;i<256;i++){
            double c=i/255.;
            LINEAR[i]=c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4);
        }
    }
    private static double f(double v){return v>.00885645168?Math.cbrt(v):(903.296296*v+16)/116;}
    private static double inv(double v){return v>6./29?v*v*v:(116*v-16)/903.296296;}
    private static double rgb(double v){
        return 255*Math.max(0,Math.min(1,v<=.0031308?12.92*v:1.055*Math.pow(v,1/2.4)-.055));
    }
    private static void lab(double r,double g,double b,double[] out){
        double x=f((.4124564*r+.3575761*g+.1804375*b)/.95047);
        double y=f(.2126729*r+.7151522*g+.072175*b);
        double z=f((.0193339*r+.119192*g+.9503041*b)/1.08883);
        out[0]=116*y-16;out[1]=500*(x-y);out[2]=200*(y-z);
    }
    static double[] profile(int[] pixels){
        double[] sums=new double[6],v=new double[3];
        int count=0;
        for(int i=0;i<pixels.length;i+=Math.max(1,pixels.length/32768)){
            int p=pixels[i];
            if((p>>>24)<128)continue;
            lab(LINEAR[p>>16&255],LINEAR[p>>8&255],LINEAR[p&255],v);
            for(int k=0;k<3;k++){sums[k]+=v[k];sums[k+3]+=v[k]*v[k];}
            count++;
        }
        if(count==0)return null;
        for(int k=0;k<3;k++){
            sums[k]/=count;
            sums[k+3]=Math.sqrt(Math.max(0,sums[k+3]/count-sums[k]*sums[k]));
        }
        return sums;
    }
    private final float[][] delta=new float[3][N*N*N];
    ReferenceLook(double[] from,double[] to){
        double[] v=new double[3];
        for(int b=0;b<N;b++)for(int g=0;g<N;g++)for(int r=0;r<N;r++){
            int index=r+N*(g+N*b);
            int red=Math.min(255,r*16),green=Math.min(255,g*16),blue=Math.min(255,b*16);
            lab(LINEAR[red],LINEAR[green],LINEAR[blue],v);
            for(int k=0;k<3;k++){
                double gain=from[k+3]<1?1:Math.max(.5,Math.min(2,to[k+3]/from[k+3]));
                v[k]=to[k]+(v[k]-from[k])*gain;
            }
            double fy=(v[0]+16)/116;
            double x=.95047*inv(fy+v[1]/500),y=inv(fy),z=1.08883*inv(fy-v[2]/200);
            delta[0][index]=(float)(rgb(3.2404542*x-1.5371385*y-.4985314*z)-red);
            delta[1][index]=(float)(rgb(-.969266*x+1.8760108*y+.041556*z)-green);
            delta[2][index]=(float)(rgb(.0556434*x-.2040259*y+1.0572252*z)-blue);
        }
    }
    private static float weight(int c){return (c&15)/(c>=240?15f:16f);}
    private static float plane(float[] a,int i,float u,float v){
        return (a[i]*(1-u)+a[i+1]*u)*(1-v)+(a[i+N]*(1-u)+a[i+N+1]*u)*v;
    }
    void apply(int[] pixels,int percent){
        apply(pixels,percent,pixels.length);
    }
    void apply(int[] pixels,int percent,int length){
        if(percent<=0)return;
        float mix=Math.min(100,percent)/100f;
        for(int i=0;i<length;i++){
            int p=pixels[i],r=p>>16&255,g=p>>8&255,b=p&255;
            int base=(r>>4)+N*((g>>4)+N*(b>>4));
            float u=weight(r),v=weight(g),w=weight(b);
            int result=p&0xff000000;
            for(int k=0;k<3;k++){
                float[] a=delta[k];
                float change=plane(a,base,u,v)*(1-w)+plane(a,base+N*N,u,v)*w;
                int shift=16-8*k;
                result|=Filters.channel((p>>shift&255)+mix*change)<<shift;
            }
            pixels[i]=result;
        }
    }
}
