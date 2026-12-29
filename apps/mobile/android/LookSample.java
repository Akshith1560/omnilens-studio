package studio.omnilens.engine;

import android.graphics.Bitmap;

final class LookSample {
    static double[] extract(Bitmap photo){
        int width=photo.getWidth(),height=photo.getHeight();
        double scale=Math.min(1,160./Math.max(width,height));
        width=Math.max(1,(int)(width*scale));
        height=Math.max(1,(int)(height*scale));
        Bitmap small=Bitmap.createScaledBitmap(photo,width,height,true);
        int[] pixels=new int[width*height];
        small.getPixels(pixels,0,width,0,0,width,height);
        return ReferenceLook.profile(pixels);
    }
}
