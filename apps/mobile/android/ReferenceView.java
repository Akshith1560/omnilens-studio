package studio.omnilens.engine;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.widget.ImageView;

final class ReferenceView extends ImageView {
    private final Paint divider=new Paint();
    private boolean split,mirrored;
    OverlayGeometry.Side side=OverlayGeometry.Side.LEFT;
    private final float[] clip=new float[4];
    private float fraction=.5f;
    private int opacity=32;

    final OverlayGeometry frame=new OverlayGeometry();
    boolean locked,adjusting;
    private float previousX,previousY,span,previousAngle;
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
        if(frame.degrees!=0){
            float cover=frame.cover(w,h);
            canvas.rotate(frame.degrees,w/2f,h/2f);
            canvas.scale(cover,cover,w/2f,h/2f);
        }
        if(mirrored)canvas.scale(-1,1,w/2f,0);
    }
    @Override protected void onDraw(Canvas canvas){
        float edge=(side.horizontal?getHeight():getWidth())*fraction;
        int state=canvas.save();
        if(split){
            side.bounds(fraction,getWidth(),getHeight(),clip);
            canvas.clipRect(clip[0],clip[1],clip[2],clip[3]);
        }
        transform(canvas,getWidth(),getHeight());
        super.onDraw(canvas);
        canvas.restoreToCount(state);
        if(split){
            if(side.horizontal)canvas.drawLine(0,edge,getWidth(),edge,divider);
            else canvas.drawLine(edge,0,edge,getHeight(),divider);
        }
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        if(getDrawable()==null||getWidth()==0||getHeight()==0)return false;
        if(!split){
            if(locked)return false;
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                if(adjusting){adjusting=false;frame.settle();invalidate();changed.run();}
                return true;
            }
            if(action==MotionEvent.ACTION_POINTER_UP){span=-1;return true;}
            float x=event.getX(),y=event.getY(),distance=0,angle=0;
            if(event.getPointerCount()>1){
                angle=(float)Math.toDegrees(Math.atan2(event.getY(1)-y,event.getX(1)-x));
                distance=(float)Math.hypot(x-event.getX(1),y-event.getY(1));
                x=(x+event.getX(1))/2;y=(y+event.getY(1))/2;
            }
            x/=getWidth();y/=getHeight();
            if(action==MotionEvent.ACTION_MOVE&&span>=0&&(distance>0||frame.scale>1)){
                if(!adjusting){adjusting=true;changed.run();}
                float minimum=12*getResources().getDisplayMetrics().density;
                boolean stable=span>=minimum&&distance>=minimum;
                if(stable)frame.rotate(angle-previousAngle);
                frame.move(previousX,previousY,x,y,stable?distance/span:1);
                invalidate();
            }
            previousX=x;previousY=y;span=distance;previousAngle=angle;
            return true;
        }
        if(event.getActionMasked()!=MotionEvent.ACTION_CANCEL){
            fraction=side.position(event.getX(),event.getY(),getWidth(),getHeight());
            invalidate();
        }
        return true;
    }
}
