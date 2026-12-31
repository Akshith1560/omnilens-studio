package studio.omnilens.engine;

/** Edit a mutable image with one original neighbor row on either side of each strip. */
final class StripRenderer {
    interface Rows {
        void read(int[] pixels,int y,int height);
        void write(int[] pixels,int offset,int y,int height);
    }
    static boolean fits(int width,int height,long free){
        long count=(long)width*height;
        return width>0&&height>0&&width<=16384&&height<=16384&&count<=16000000
            &&free>=count*8+32L*1024*1024;
    }
    static boolean fitsExport(int width,int height,long free,boolean webp){
        // Leave additional room for WebP encoder scratch buffers.
        return fits(width,height,free)&&(!webp||free>=16L*width*height+32L*1024*1024);
    }
    static void whiteMatte(int[] pixels,int start,int length){
        for(int i=start;i<start+length;i++){
            int p=pixels[i],a=p>>>24;
            if(a==255)continue;
            int bg=255*(255-a)+127;
            int r=(((p>>>16)&255)*a+bg)/255;
            int g=(((p>>>8)&255)*a+bg)/255;
            int b=((p&255)*a+bg)/255;
            pixels[i]=0xff000000|(r<<16)|(g<<8)|b;
        }
    }
    // Keep the currently selected filter out of the base for replacement previews.
    static void beforeFilter(int[] input,int[] pixels,int length,int width,EditHistory.State state,ReferenceLook look){
        int[] sliders=state.sliders;
        PreviewPixels.edit(input,pixels,length,width,(sliders[0]-50)*.06f,sliders[1]/50f,sliders[2]/100f,sliders[3]/100f);
        if(look!=null)look.apply(pixels,state.match,length);
    }
    static void render(Rows image,int width,int height,EditHistory.State state,ReferenceLook look){
        int[] sliders=state.sliders;
        int rows=Math.max(1,262144/width);
        int[] previous=new int[width];
        int[] input=new int[Math.min(height,rows+2)*width];
        // Sharpening needs unmodified neighbors. Point operations can run in place.
        int[] pixels=sliders[3]==0?input:new int[input.length];
        for(int y=0;y<height;y+=rows){
            int n=Math.min(rows,height-y);
            int top=y==0?0:1,bottom=y+n==height?0:1;
            int length=(top+n+bottom)*width;
            image.read(input,y-top,top+n+bottom);
            if(top!=0)System.arraycopy(previous,0,input,0,width);
            System.arraycopy(input,(top+n-1)*width,previous,0,width);
            beforeFilter(input,pixels,length,width,state,look);
            Filters.apply(pixels,state.filter,state.strength,length);
            image.write(pixels,top*width,y,n);
        }
    }
}
