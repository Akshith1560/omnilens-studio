package studio.omnilens.engine;

import java.util.Arrays;

public class PortraitStripTest {
    public static void main(String[] args){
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
