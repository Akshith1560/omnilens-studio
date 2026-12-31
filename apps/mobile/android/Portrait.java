package studio.omnilens.engine;

import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.nio.*;
import org.tensorflow.lite.Interpreter;

final class Portrait {
    private static ByteBuffer buffer(int count){
        return ByteBuffer.allocateDirect(count).order(ByteOrder.nativeOrder());
    }
    static final class InvalidModel extends IOException { private static final long serialVersionUID=1L; }
    static final class NoSubject extends IOException { private static final long serialVersionUID=1L; }
    static Bitmap mask(Context context, Bitmap original) throws IOException {
        ByteBuffer weights;
        try(InputStream in=context.getAssets().open("selfie.tflite")){
            ByteArrayOutputStream stream=new ByteArrayOutputStream();
            byte[] block=new byte[8192];
            int n;
            while((n=in.read(block))!=-1)stream.write(block,0,n);
            weights=buffer(stream.size());weights.put(stream.toByteArray());weights.rewind();
        }
        int side=256,count=side*side;
        int[] rgb=new int[count];
        Bitmap small=Bitmap.createScaledBitmap(original,side,side,true);
        small.getPixels(rgb,0,side,0,0,side,side);
        ByteBuffer input=buffer(count*12),output=buffer(count*4);
        for(int color:rgb)input.putFloat(Color.red(color)/255f).putFloat(Color.green(color)/255f).putFloat(Color.blue(color)/255f);
        input.rewind();
        try(Interpreter engine=new Interpreter(weights,new Interpreter.Options().setNumThreads(2))){
            if(engine.getInputTensorCount()!=1||engine.getOutputTensorCount()!=1)throw new InvalidModel();
            org.tensorflow.lite.Tensor in=engine.getInputTensor(0),out=engine.getOutputTensor(0);
            if(in.dataType()!=org.tensorflow.lite.DataType.FLOAT32||out.dataType()!=org.tensorflow.lite.DataType.FLOAT32||
                !NativeFailure.validTensor(in.shape(),3)||!NativeFailure.validTensor(out.shape(),1))throw new InvalidModel();
            engine.run(input,output);
        }
        output.rewind();
        int high=0;
        for(int i=0;i<count;i++){
            int alpha=NativeFailure.maskAlpha(output.getFloat());
            if(alpha<0)throw new InvalidModel();
            rgb[i]=alpha<<24;high=Math.max(high,alpha);
        }
        if(high<100)throw new NoSubject();
        return Bitmap.createBitmap(rgb,side,side,Bitmap.Config.ARGB_8888);
    }
    static Bitmap apply(Bitmap src,Bitmap mask,int mode){
        int w=src.getWidth(),h=src.getHeight();
        Bitmap fg=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(fg);c.drawBitmap(src,0,0,null);
        Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.drawBitmap(mask,null,new Rect(0,0,w,h),p);
        if(mode==1)return fg;
        Bitmap bg=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas target=new Canvas(bg);
        p.setXfermode(null);
        if(mode==2){
            Bitmap tiny=Bitmap.createScaledBitmap(src,Math.max(1,w/32),Math.max(1,h/32),true);
            target.drawBitmap(tiny,null,new Rect(0,0,w,h),p);
        }else{
            ColorMatrix gray=new ColorMatrix();gray.setSaturation(0);
            p.setColorFilter(new ColorMatrixColorFilter(gray));
            target.drawBitmap(src,0,0,p);
        }
        target.drawBitmap(fg,0,0,null);
        return bg;
    }
}
