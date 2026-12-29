package studio.omnilens.engine;

import java.util.ArrayList;

final class ExposureSteps {
    static final long SECOND=1000000000L;
    static final long PREVIEW_LIMIT=SECOND/15;
    final ArrayList<Integer> iso=new ArrayList<>();
    final ArrayList<Long> times=new ArrayList<>();
    ExposureSteps(int low,int high,long shortest,long longest,long frameLimit){
        if(low<=0||high<low||shortest<=0||shortest>PREVIEW_LIMIT)return;
        iso.add(low);
        for(int i:new int[]{25,50,64,80,100,125,160,200,250,320,400,500,640,800,1000,1250,1600,2000,2500,3200,4000,5000,6400,8000,10000,12800,16000,25600,51200})
            if(i>low&&i<high)iso.add(i);
        if(high>low)iso.add(high);
        long end=Math.min(longest,frameLimit);
        for(int d:new int[]{8000,6400,5000,4000,3200,2500,2000,1600,1250,1000,800,640,500,400,320,250,200,160,125,100,80,60,50,48,40,30,25,20,15,10,8,6,5,4,3,2}){
            long t=SECOND/d;
            if(t>=shortest&&t<=end)times.add(t);
        }
        for(int seconds:new int[]{1,2,3,4,5,6,8,10,15,20,25,30}){
            long t=seconds*SECOND;
            if(t>=shortest&&t<=end)times.add(t);
        }
    }
    static String label(long time){
        return time>=SECOND?(time/SECOND)+" s":"1/"+Math.round((double)SECOND/time)+" s";
    }
    static long duration(long time,boolean still){return still?time:Math.min(time,PREVIEW_LIMIT);}
}
