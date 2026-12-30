package studio.omnilens.engine;

// Camera UI thread only. A new selection invalidates even a late reply for the same photo.
final class ReferenceMask<T> {
    private long generation;
    private T mask;
    private boolean pending;
    private int style,ink;

    // A pending detection is independent of the requested presentation.
    boolean retarget(int nextStyle,int nextInk){
        if(nextStyle!=2&&nextStyle!=4)return false;
        style=nextStyle;
        ink=nextInk;
        return pending;
    }
    int style(){return style;}
    int ink(){return ink;}
    long start(){pending=true;return ++generation;}
    void cancel(){pending=false;generation++;}

    T get(){return mask;}
    void reset(){cancel();mask=null;}
    boolean accept(long request,T result){
        if(request!=generation||!pending)return false;
        pending=false;
        if(result==null)return false;
        mask=result;
        return true;
    }
}
