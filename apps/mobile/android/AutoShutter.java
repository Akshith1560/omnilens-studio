package studio.omnilens.engine;

/** One explicit arming permits at most one capture. */
final class AutoShutter {
    static final int HOLD_MS=600, MAX_GAP_MS=350;
    private static final String DETAIL="Need clearer outlines", SENSOR="Waiting for angle sensor", ANGLE="Match the pinned angle";
    static String guidance(String cue,boolean pinned,boolean aligned,long now,long sample){
        if(cue.isEmpty())return DETAIL;
        if(pinned&&!fresh(now,sample))return SENSOR;
        if(pinned&&!aligned)return ANGLE;
        return cue;
    }
    private String waiting="Match 95%";
    // Only confirmed frames advance the indicator. Wall time alone cannot trigger a shot.
    String holdLabel(){
        if(!armed)return "";
        if(first<0)return "Auto shot • "+waiting;
        return "Hold steady • "+(100*(last-first)/HOLD_MS)+"%";
    }
    private long first=-1,last=-1;
    private boolean armed;
    boolean armed(){return armed;}
    private long generation;
    long frameToken(){return generation;}
    boolean current(long token){return token==generation;}
    // Invalidate in-flight preview copies even when cancelling an unarmed session.
    void arm(boolean enabled){generation++;armed=enabled;reset();}
    void reset(){first=last=-1;waiting="Match 95%";}
    void angleBlocked(boolean stale){
        reset();
        waiting=stale?SENSOR:ANGLE;
    }
    boolean updateFrame(long now,int intersection,int union,boolean pinned,boolean aligned,long sample,String cue){
        // The coach withholds its cue when either edge map lacks detail.
        if(cue.isEmpty()){
            reset();
            waiting=DETAIL;
            return false;
        }
        return update(now,intersection,union,pinned,aligned,sample);
    }
    static boolean fresh(long now,long sample){
        return sample>0&&now>=sample&&now-sample<=MAX_GAP_MS;
    }
    // A delayed PixelCopy callback cannot count toward a continuous hold.
    boolean acceptFrame(long requested,long delivered){
        if(fresh(delivered,requested))return true;
        reset();
        return false;
    }
    static int percent(int intersection,int union){
        return union<=0?0:(int)(100L*intersection/union);
    }
    boolean update(long now,int intersection,int union){
        return update(now,intersection,union,false,false,0);
    }
    boolean update(long now,int intersection,int union,boolean pinned,boolean aligned,long sample){
        if(pinned&&(!aligned||!fresh(now,sample))){
            angleBlocked(!fresh(now,sample));
            return false;
        }
        if(!armed||union<64||intersection>union||100L*intersection<95L*union){
            reset();
            return false;
        }
        if(first<0||now<last||now-last>MAX_GAP_MS)first=now;
        last=now;
        if(now-first<HOLD_MS)return false;
        arm(false);
        return true;
    }
}
