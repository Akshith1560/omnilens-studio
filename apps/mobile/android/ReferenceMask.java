package studio.omnilens.engine;

// Camera UI thread only. A new selection invalidates even a late reply for the same photo.
final class ReferenceMask<T> {
    private long generation;
    private T mask;

    long selection(){return generation;}
    T get(){return mask;}
    void reset(){generation++;mask=null;}
    boolean accept(long request,T result){
        if(request!=generation||result==null)return false;
        mask=result;
        return true;
    }
}
