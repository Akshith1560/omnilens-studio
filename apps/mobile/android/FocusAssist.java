package studio.omnilens.engine;

final class FocusAssist {
    static final int[] COLORS={0,0xffff3344,0xff00ffff,0xffffff00};
    static float distance(float limit,int percent){
        if(!(limit>0)||Float.isInfinite(limit))throw new IllegalArgumentException();
        return limit*(Math.max(0,Math.min(100,percent))/100f);
    }
    static void mark(int[] source,int[] marks,int w,int color){
        int n=source.length;
        for(int i=0;i<n;i++){
            int p=source[i];
            source[i]=((p>>16)&255)+2*((p>>8)&255)+(p&255);
        }
        for(int i=w+1;i<n-w-1;i++){
            if(i%w==0||i%w==w-1||marks[i]!=0)continue;
            int laplace=4*source[i]-source[i-1]-source[i+1]-source[i-w]-source[i+w];
            if(Math.abs(laplace)>=320)marks[i]=color;
        }
    }
}
