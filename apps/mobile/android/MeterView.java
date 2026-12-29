package studio.omnilens.engine;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class MeterView extends View {
    private final PreviewMeter meter=new PreviewMeter();
    private final int[] detail=new int[96*128];
    private boolean histogram;
    private final int[] pixels=new int[96*128];
    private final Bitmap marks=Bitmap.createBitmap(96,128,Bitmap.Config.ARGB_8888);
    private final Paint paint=new Paint();
    private final Rect bounds=new Rect();
    private final int[] colors={0xffff6767,0xff72ef93,0xff79baff};
    private String label="";
    MeterView(Context context){super(context);setVisibility(GONE);}
    void clear(){setVisibility(GONE);}
    void update(Bitmap sample,FrameWindow window,boolean rgb,int color){
        histogram=rgb;
        sample.getPixels(pixels,0,96,0,0,96,128);
        if(color!=0)System.arraycopy(pixels,0,detail,0,pixels.length);
        if(rgb){
            meter.measure(pixels,96,window);
            if(meter.count==0){clear();return;}
        }else java.util.Arrays.fill(pixels,0);
        if(color!=0){
            FocusAssist.mark(detail,pixels,96,color);
            window.mask(pixels,96);
        }
        marks.setPixels(pixels,0,96,0,0,96,128);
        label="Preview RGB   High "+Math.round(100f*meter.high/meter.count)+"%   Low "+Math.round(100f*meter.low/meter.count)+"%";
        setContentDescription(rgb?label:"Focus peaking");
        setVisibility(VISIBLE);invalidate();
    }
    @Override protected void onDraw(Canvas c){
        bounds.set(0,0,getWidth(),getHeight());
        c.drawBitmap(marks,null,bounds,null);
        if(!histogram)return;
        float unit=Math.min(getResources().getDisplayMetrics().density,getWidth()/216f);
        c.save();c.scale(unit,unit);
        paint.setColor(0xcc101216);c.drawRect(6,6,210,88,paint);
        paint.setStrokeWidth(1.4f);paint.setAntiAlias(true);
        for(int k=0;k<3;k++){
            paint.setColor(colors[k]);
            for(int i=0;i<64;i++){
                float x=12+3*i+k*.8f;
                float height=52*(float)Math.sqrt(meter.bins[k][i]/(double)meter.peak);
                c.drawLine(x,64,x,64-height,paint);
            }
        }
        paint.setColor(Color.WHITE);paint.setTextSize(11);c.drawText(label,12,81,paint);
        c.restore();
    }
}
