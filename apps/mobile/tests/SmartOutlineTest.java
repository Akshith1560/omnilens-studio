package studio.omnilens.engine;

import java.util.Arrays;

public class SmartOutlineTest {
    static int[] step(int w,int h,int gray){
        int[] p=new int[w*h];
        for(int y=0;y<h;y++)Arrays.fill(p,y*w+w/2,(y+1)*w,0xff000000|gray*0x010101);
        return p;
    }
    public static void main(String[] args){
        ReferenceMask<Object> cache=new ReferenceMask<>();
        assert !cache.retarget(2,0);
        long failed=cache.start();
        Object original=new Object(),next=new Object();
        assert cache.get()==null&&!cache.accept(failed,null);
        assert !cache.retarget(4,1);
        long first=cache.start();
        for(int i=0;i<100;i++)assert cache.retarget(i%2==0?2:4,i%6);
        assert cache.style()==4&&cache.ink()==3;
        assert cache.accept(first,original);
        for(int i=0;i<6;i++)assert cache.get()==original;
        cache.reset();
        assert cache.get()==null&&!cache.accept(first,original);
        long cancelled=cache.start();
        assert !cache.retarget(3,0);
        cache.cancel();
        long current=cache.start();
        assert !cache.accept(cancelled,original);
        assert cache.retarget(2,5);
        assert cache.accept(current,next);
        assert !cache.accept(current,original);
        assert !cache.accept(first,original)&&cache.get()==next;
        cache.reset();
        assert cache.get()==null;
        System.out.println("Reference mask passed: 100 pending switches, cancellation, duplicate delivery, reuse, null retry, replacement, stale reply and clear");
        for(int preset=0;preset<SmartOutline.labels.length;preset++){
            int[] lines=new int[15];
            lines[5]=SmartOutline.INK;
            SmartOutline.paint(lines,5,preset);
            assert (lines[5]>>>24)==255;
            for(int i=0;i<lines.length;i++){
                if(i==5)continue;
                boolean border=preset==5&&(i==0||i==6||i==10);
                assert lines[i]==(border?0xff000000:0);
            }
            if(preset==5)assert lines[5]==0xffffffff;
        }
        System.out.println("Six outline presets passed, including border isolation at row edges");
        int[] mask=new int[1024*768];
        Arrays.fill(mask,0xff000000);
        assert SmartOutline.silhouette(mask,1024,768)==0;
        assert SmartOutline.silhouette(mask,1024,768)==0;
        for(int y=0;y<768;y++)for(int x=0;x<1024;x++)
            mask[y*1024+x]=x<512?0x7fffffff:0x80000000;
        assert SmartOutline.silhouette(mask,1024,768)==1536;
        for(int i=0;i<mask.length;i++)
            assert mask[i]==(i%1024==511||i%1024==512?SmartOutline.INK:0);
        int[] row={0,0,-1,-1};
        assert SmartOutline.silhouette(row,1,4)==2;
        assert Arrays.equals(row,new int[]{0,SmartOutline.INK,SmartOutline.INK,0});
        System.out.println("Silhouette passed: solid, empty, threshold, cropped edges and vertical transitions");
        int[] p=step(1024,1024,255);
        assert SmartOutline.draw(p,1024,1024)==1020;
        for(int y=2;y<1022;y++)assert p[y*1024+511]==SmartOutline.INK;
        for(int pixel:p)assert pixel==0||pixel==SmartOutline.INK;
        p=step(100,80,24);
        assert SmartOutline.draw(p,100,80)==0;
        p=step(100,80,24);
        // An abrupt corner disconnects the faint segment after thinning.
        for(int y=0;y<20;y++)Arrays.fill(p,y*100+50,(y+1)*100,0xffffffff);
        SmartOutline.draw(p,100,80);
        assert p[10*100+49]==SmartOutline.INK && p[70*100+49]==0;
        p=step(100,80,24);
        // A gradual contrast change keeps the gradient normal horizontal.
        for(int y=0;y<40;y++)Arrays.fill(p,y*100+50,(y+1)*100,0xff000000|(64-y)*0x010101);
        SmartOutline.draw(p,100,80);
        assert p[70*100+49]==SmartOutline.INK;
        p=new int[128*96];
        for(int y=0;y<96;y++)for(int x=0;x<128;x++)p[y*128+x]=x>y?0xffffffff:0xff000000;
        assert SmartOutline.draw(p,128,96)>85;
        p=new int[20*20];
        Arrays.fill(p,0x00ffffff);
        assert SmartOutline.draw(p,20,20)==0;
        assert SmartOutline.draw(new int[3],1,3)==0;
        try{SmartOutline.draw(new int[1025],1025,1);throw new AssertionError();}
        catch(IllegalArgumentException expected){}
        System.out.println("Smart outline passed: 1024 square, thinning, weak edges, connectivity, diagonal, transparency and bounds");
    }
}
