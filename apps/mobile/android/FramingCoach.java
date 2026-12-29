package studio.omnilens.engine;

final class FramingCoach {
    private String previous="",spoken="";
    private long since,lastSpeech=-10000;

    static String cue(int[] reference,int[] live,int width){
        if(width<=0||reference.length!=live.length||live.length%width!=0)
            throw new IllegalArgumentException("Mismatched edge maps");
        int n=0,m=0,common=0;
        double rx=0,ry=0,x=0,y=0;
        for(int i=0;i<live.length;i++){
            if(reference[i]!=0){n++;rx+=i%width;ry+=i/width;}
            if(live[i]!=0){m++;x+=i%width;y+=i/width;if(reference[i]!=0)common++;}
        }
        if(Math.min(n,m)<64)return "";
        if(common>=0.95*(n+m-common))return "Hold steady";
        double dx=(x/m-rx/n)/width,dy=(y/m-ry/n)/(live.length/width);
        if(Math.max(Math.abs(dx),Math.abs(dy))<0.06)return "Align outlines";
        if(Math.abs(dx)>Math.abs(dy))return dx>0?"Pan right":"Pan left";
        return dy>0?"Tilt down":"Tilt up";
    }
    void reset(){previous=spoken="";lastSpeech=-10000;}
    boolean shouldSpeak(String cue,long now){
        if(!previous.equals(cue)){previous=cue;since=now;return false;}
        if(cue.isEmpty()||now-since<400||now-lastSpeech<(spoken.equals(cue)?8000:2500))return false;
        spoken=cue;lastSpeech=now;return true;
    }
}
