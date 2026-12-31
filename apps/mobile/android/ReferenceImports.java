package studio.omnilens.engine;

import java.util.concurrent.*;

// Camera UI thread owns submission and cancellation. Some providers ignore interrupts.
final class ReferenceImports {
    private final ThreadPoolExecutor workers=new ThreadPoolExecutor(2,2,30,TimeUnit.SECONDS,
        new ArrayBlockingQueue<Runnable>(1));
    private FutureTask<Void> current;
    private final java.util.concurrent.atomic.AtomicInteger decoding=new java.util.concurrent.atomic.AtomicInteger();

    interface Decoder<T>{T run(int edge)throws java.io.IOException;}
    <T> T decode(java.util.function.BooleanSupplier cancelled,Decoder<T> decoder)throws java.io.IOException{
        int edge=decoding.incrementAndGet()==1?1024:768;
        try{
            if(cancelled.getAsBoolean())throw new CancellationException();
            try{return decoder.run(edge);}
            catch(OutOfMemoryError exhausted){
                if(cancelled.getAsBoolean())throw new CancellationException();
                return decoder.run(edge/2);
            }
        }finally{decoding.decrementAndGet();}
    }

    ReferenceImports(){workers.allowCoreThreadTimeOut(true);}

    void cancel(){
        if(current==null)return;
        current.cancel(true);
        workers.remove(current);
        current=null;
    }
    void replace(Runnable task){
        cancel();
        current=new FutureTask<>(task,null);
        workers.execute(current);
    }
    void close(){
        cancel();
        workers.shutdownNow();
    }
}
