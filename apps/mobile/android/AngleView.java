package studio.omnilens.engine;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class AngleView extends View {
    final AngleTarget target=new AngleTarget();
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float unit;
    AngleView(Context context){
        super(context);
        unit=getResources().getDisplayMetrics().density;
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(2*unit);
        pen.setShadowLayer(2*unit,0,0,Color.BLACK);
        setVisibility(GONE);
    }
    @Override protected void onDraw(Canvas canvas){
        if(!target.pinned())return;
        float cx=getWidth()/2f,cy=getHeight()/2f;
        float radius=Math.max(0,Math.min(cx,cy)-24*unit);
        float scale=(float)(radius/Math.max(30,target.error));
        float x=cx+(float)target.right*scale,y=cy-(float)target.up*scale;
        pen.setColor(Color.WHITE);
        canvas.drawCircle(cx,cy,14*unit,pen);
        canvas.drawLine(cx-22*unit,cy,cx+22*unit,cy,pen);
        pen.setColor(target.aligned()?0xff65ffec:0xffffa341);
        canvas.drawCircle(x,y,8*unit,pen);
        if(target.error<=10){
            canvas.save();
            canvas.rotate((float)target.roll,x,y);
            canvas.drawLine(x,y-6*unit,x,y-19*unit,pen);
            canvas.restore();
        }
    }
}
