package studio.omnilens.engine;

/** One explicit arming permits at most one capture. */
final class AutoShutter {
    private long first=-1,last=-1;
    private boolean armed;
    boolean armed(){return armed;}
    private long generation;
    long frameToken(){return generation;}
    boolean current(long token){return token==generation;}
    // Invalidate in-flight preview copies even when cancelling an unarmed session.
    void arm(boolean enabled){generation++;armed=enabled;reset();}
    void reset(){first=last=-1;}
    static boolean fresh(long now,long sample){
        return sample>0&&now>=sample&&now-sample<=350;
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
            reset();
            return false;
        }
        if(!armed||union<64||intersection>union||100L*intersection<95L*union){
            reset();
            return false;
        }
        if(first<0||now<last||now-last>350)first=now;
        last=now;
        if(now-first<600)return false;
        arm(false);
        return true;
    }
}
