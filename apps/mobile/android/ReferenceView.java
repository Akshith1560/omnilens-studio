package studio.omnilens.engine;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.widget.ImageView;

final class ReferenceView extends ImageView {
    private final Paint divider=new Paint();
    private boolean split,mirrored;
    private float fraction=.5f;
    private int opacity=32;

    ReferenceView(Context context){
        super(context);
        setScaleType(ScaleType.CENTER_CROP);
        divider.setColor(0xff65ffec);
        divider.setStrokeWidth(2*getResources().getDisplayMetrics().density);
        opacity(opacity);
    }
    boolean mirrored(){return mirrored;}
    void mirror(boolean value){mirrored=value;invalidate();}
    boolean split(){return split;}
    void split(boolean enabled){
        split=enabled;
        fraction=.5f;
        opacity(opacity);
        invalidate();
    }
    int opacity(){return opacity;}
    void opacity(int value){
        opacity=value;
        setAlpha(split?1f:value/100f);
    }
    @Override protected void onDraw(Canvas canvas){
        float edge=getWidth()*fraction;
        int state=canvas.save();
        if(split)canvas.clipRect(0,0,edge,getHeight());
        if(mirrored)canvas.scale(-1,1,getWidth()/2f,0);
        super.onDraw(canvas);
        canvas.restoreToCount(state);
        if(split)canvas.drawLine(edge,0,edge,getHeight(),divider);
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        if(!split)return false;
        if(event.getActionMasked()!=MotionEvent.ACTION_CANCEL){
            fraction=OverlayGeometry.fraction(event.getX(),getWidth());
            invalidate();
        }
        return true;
    }
}
