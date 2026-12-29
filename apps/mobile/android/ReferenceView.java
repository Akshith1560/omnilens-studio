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

    final OverlayGeometry frame=new OverlayGeometry();
    boolean locked,adjusting;
    private float previousX,previousY,span;
    private final Runnable changed;
    ReferenceView(Context context,Runnable changed){
        super(context);this.changed=changed;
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
    void transform(Canvas canvas,int w,int h){
        canvas.translate(frame.x*w,frame.y*h);
        canvas.scale(frame.scale,frame.scale);
        if(mirrored)canvas.scale(-1,1,w/2f,0);
    }
    @Override protected void onDraw(Canvas canvas){
        float edge=getWidth()*fraction;
        int state=canvas.save();
        if(split)canvas.clipRect(0,0,edge,getHeight());
        transform(canvas,getWidth(),getHeight());
        super.onDraw(canvas);
        canvas.restoreToCount(state);
        if(split)canvas.drawLine(edge,0,edge,getHeight(),divider);
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        if(getDrawable()==null||getWidth()==0||getHeight()==0)return false;
        if(!split){
            if(locked)return false;
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                if(adjusting){adjusting=false;changed.run();}
                return true;
            }
            if(action==MotionEvent.ACTION_POINTER_UP){span=-1;return true;}
            float x=event.getX(),y=event.getY(),distance=0;
            if(event.getPointerCount()>1){
                distance=(float)Math.hypot(x-event.getX(1),y-event.getY(1));
                x=(x+event.getX(1))/2;y=(y+event.getY(1))/2;
            }
            x/=getWidth();y/=getHeight();
            if(action==MotionEvent.ACTION_MOVE&&span>=0&&(distance>0||frame.scale>1)){
                if(!adjusting){adjusting=true;changed.run();}
                frame.move(previousX,previousY,x,y,span>1&&distance>1?distance/span:1);
                invalidate();
            }
            previousX=x;previousY=y;span=distance;
            return true;
        }
        if(event.getActionMasked()!=MotionEvent.ACTION_CANCEL){
            fraction=OverlayGeometry.fraction(event.getX(),getWidth());
            invalidate();
        }
        return true;
    }
}
