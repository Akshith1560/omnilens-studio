package studio.omnilens.engine

import android.content.Context
import android.graphics.*
import android.view.View

class AngleView(context: Context) : View(context) {
    @JvmField val target=AngleTarget()
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val unit: Float
    init {
        unit=getResources().getDisplayMetrics().density
        pen.setStyle(Paint.Style.STROKE)
        pen.setStrokeWidth(2*unit)
        pen.setShadowLayer(2*unit,0f,0f,Color.BLACK)
        setVisibility(GONE)
    }
    override fun onDraw(canvas: Canvas){
        if(!target.pinned())return
        val cx=getWidth()/2f; val cy=getHeight()/2f
        val radius=Math.max(0f,Math.min(cx,cy)-24*unit)
        val scale=(radius/Math.max(30.0,target.error)).toFloat()
        val x=cx+target.right.toFloat()*scale; val y=cy-target.up.toFloat()*scale
        pen.setColor(Color.WHITE)
        canvas.drawCircle(cx,cy,14*unit,pen)
        canvas.drawLine(cx-22*unit,cy,cx+22*unit,cy,pen)
        pen.setColor(if(target.aligned()) 0xff65ffec.toInt() else 0xffffa341.toInt())
        canvas.drawCircle(x,y,8*unit,pen)
        if(target.error<=10){
            canvas.save()
            canvas.rotate(target.roll.toFloat(),x,y)
            canvas.drawLine(x,y-6*unit,x,y-19*unit,pen)
            canvas.restore()
        }
    }
}
