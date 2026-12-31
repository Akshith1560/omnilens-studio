package studio.omnilens.engine;

import java.util.concurrent.*;

// Camera UI thread owns submission and cancellation. Some providers ignore interrupts.
final class ReferenceImports {
    private final ThreadPoolExecutor workers=new ThreadPoolExecutor(2,2,30,TimeUnit.SECONDS,
        new ArrayBlockingQueue<Runnable>(1));
    private FutureTask<Void> current;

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
