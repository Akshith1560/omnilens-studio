package studio.omnilens.engine;

/** One explicit arming permits at most one capture. */
final class AutoShutter {
    private long first=-1,last=-1;
    private boolean armed;
    boolean armed(){return armed;}
    void arm(boolean enabled){armed=enabled;reset();}
    void reset(){first=last=-1;}
    boolean update(long now,int intersection,int union){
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
