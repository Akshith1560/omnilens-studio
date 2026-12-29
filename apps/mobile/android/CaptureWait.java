package studio.omnilens.engine;

/** Main-thread ownership of one camera request until its JPEG is handed to storage. */
final class CaptureWait {
    private long sequence,pending;
    long begin(){
        if(waiting())throw new IllegalStateException("Still awaiting JPEG");
        pending=++sequence;
        return pending;
    }
    boolean waiting(){return pending!=0;}
    boolean owns(long token){return waiting()&&pending==token;}
    boolean finish(){
        if(!waiting())return false;
        pending=0;
        return true;
    }
    static long timeoutMs(long shutterNanos){
        return 15000L+Math.max(0,shutterNanos)/1000000L;
    }
}
