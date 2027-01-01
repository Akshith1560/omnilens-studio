package studio.omnilens.engine

import android.content.Context
import android.graphics.*
import android.view.View

class MeterView(context: Context) : View(context) {
    private val meter=PreviewMeter()
    private val detail=IntArray(96*128)
    private var histogram=false
    private val pixels=IntArray(96*128)
    private val marks=Bitmap.createBitmap(96,128,Bitmap.Config.ARGB_8888)
    private val paint=Paint()
    private val bounds=Rect()
    private val colors=intArrayOf(0xffff6767.toInt(),0xff72ef93.toInt(),0xff79baff.toInt())
    private var label=""
    init {setVisibility(GONE);}
    fun clear(){setVisibility(GONE);}
    fun update(sample: Bitmap, window: FrameWindow, rgb: Boolean, color: Int){
        histogram=rgb
        sample.getPixels(pixels,0,96,0,0,96,128)
        if(color!=0)System.arraycopy(pixels,0,detail,0,pixels.size)
        if(rgb){
            meter.measure(pixels,96,window)
            if(meter.count==0){clear();return;}
        } else java.util.Arrays.fill(pixels,0)
        if(color!=0){
            FocusAssist.mark(detail,pixels,96,color)
            window.mask(pixels,96)
        }
        marks.setPixels(pixels,0,96,0,0,96,128)
        label="Preview RGB   High "+Math.round(100f*meter.high/meter.count)+"%   Low "+Math.round(100f*meter.low/meter.count)+"%"
        setContentDescription(if(rgb) label else "Focus peaking")
        setVisibility(VISIBLE);invalidate()
    }
    override fun onDraw(c: Canvas){
        bounds.set(0,0,getWidth(),getHeight())
        c.drawBitmap(marks,null,bounds,null)
        if(!histogram)return
        val unit=Math.min(getResources().getDisplayMetrics().density,getWidth()/216f)
        c.save();c.scale(unit,unit)
        paint.setColor(0xcc101216.toInt());c.drawRect(6f,6f,210f,88f,paint)
        paint.setStrokeWidth(1.4f);paint.setAntiAlias(true)
        for(k in 0 until 3){
            paint.setColor(colors[k])
            for(i in 0 until 64){
                val x=12+3*i+k*.8f
                val height=52*Math.sqrt(meter.bins[k][i]/meter.peak.toDouble()).toFloat()
                c.drawLine(x,64f,x,64-height,paint)
            }
        }
        paint.setColor(Color.WHITE);paint.setTextSize(11f);c.drawText(label,12f,81f,paint)
        c.restore()
    }
}
