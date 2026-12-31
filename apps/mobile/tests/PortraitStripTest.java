package studio.omnilens.engine;

import java.util.Arrays;

public class PortraitStripTest {
    public static void main(String[] args){
        int width=1600,height=1600;
        int[] sample=new java.util.Random(51).ints(width*height).toArray();
        int[] expectedFrame=sample.clone();
        EditHistory.State state=new EditHistory.State(new int[]{65,75,20,80},9,60,0,3,null);
        PreviewPixels.edit(expectedFrame,width,15*.06f,1.5f,.2f,.8f);
        Filters.apply(expectedFrame,9,60);
        int[] peak={0};
        StripRenderer.Rows preview=new StripRenderer.Rows(){
            public void read(int[] a,int y,int n){
                peak[0]=Math.max(peak[0],a.length);
                System.arraycopy(sample,y*width,a,0,n*width);
            }
            public void write(int[] a,int start,int y,int n){System.arraycopy(a,start,sample,y*width,n*width);}
        };
        StripRenderer.render(preview,width,height,state,null);
        PortraitStrip.apply(preview,width,height,3,new PortraitStrip.Map(new int[]{0x80000000},1,1),null,false);
        for(int i=0;i<sample.length;i++)assert sample[i]==PortraitStrip.composite(expectedFrame[i],128,3,0);
        assert peak[0]<=262144+2*width;
        System.out.println("1600 square filtered portrait matched whole frame, largest row buffer in pixels: "+peak[0]);
        int red=0xffff0000,blue=0xff0000ff;
        assert PortraitStrip.composite(red,0,1,0)>>>24==0;
        assert PortraitStrip.composite(0x80ff0000,128,1,0)==0x40ff0000;
        assert PortraitStrip.composite(red,128,2,blue)==0xff80007f;
        assert PortraitStrip.composite(red,0,3,0)==0xff363636;
        assert PortraitStrip.composite(red,255,3,0)==red;
        int w=1024,h=513;
        int[] data=new int[w*h];
        PortraitStrip.Map mask=new PortraitStrip.Map(new int[]{0,0xff000000},1,2);
        PortraitStrip.Map blur=new PortraitStrip.Map(new int[]{blue},1,1);
        StripRenderer.Rows rows=new StripRenderer.Rows(){
            public void read(int[] a,int y,int n){System.arraycopy(data,y*w,a,0,n*w);}
            public void write(int[] a,int start,int y,int n){System.arraycopy(a,start,data,y*w,n*w);}
        };
        for(int mode=1;mode<=3;mode++)for(boolean jpeg:new boolean[]{false,true}){
            Arrays.fill(data,red);
            PortraitStrip.apply(rows,w,h,mode,mask,blur,jpeg);
            for(int y=0;y<h;y++){
                int alpha=(int)Math.round(Math.max(0,Math.min(1,2*(y+.5)/h-.5))*255);
                int expected=PortraitStrip.composite(red,alpha,mode,blue);
                if(jpeg&&mode==1)expected=red|(255-alpha)*257;
                for(int x=0;x<w;x++)assert data[y*w+x]==expected:"mode "+mode+" row "+y;
            }
        }
        System.out.println("Portrait strips passed: cutout, blur, color pop, partial alpha, white backing, 3,151,872 output pixels");
    }
}
