package studio.omnilens.engine;

final class EvRange {
    final int min,max;
    final double step;

    EvRange(int lower,int upper,int numerator,int denominator){
        if(lower>0||upper<0||numerator<=0||denominator<=0){
            min=max=0;step=0;return;
        }
        // Integer arithmetic keeps the endpoints exact for third-stop sensors.
        int limit=(int)Math.min(Integer.MAX_VALUE/2,4L*denominator/numerator);
        min=Math.max(-limit,lower);
        max=Math.min(limit,upper);
        step=numerator/(double)denominator;
    }
    int clamp(int index){return Math.max(min,Math.min(max,index));}
    boolean supported(){return min<max;}
    int fromProgress(int progress){return clamp(progress+min);}
    int progress(int index){return clamp(index)-min;}
}
