package studio.omnilens.engine;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ReferenceImportsTest {
    public static void main(String[] args)throws Exception{
        ReferenceImports imports=new ReferenceImports();
        CountDownLatch release=new CountDownLatch(1),done=new CountDownLatch(1);
        AtomicInteger stale=new AtomicInteger();
        try{
            for(int i=0;i<2;i++){
                CountDownLatch started=new CountDownLatch(1);
                imports.replace(()->{
                    started.countDown();
                    while(true){
                        try{release.await();return;}
                        catch(InterruptedException blocked){/* simulate uninterruptible I/O */}
                    }
                });
                assert started.await(3,TimeUnit.SECONDS);
            }
            for(int i=0;i<100;i++)imports.replace(stale::incrementAndGet);
            imports.cancel();
            imports.replace(done::countDown);
            assert done.getCount()==1;
            release.countDown();
            assert done.await(3,TimeUnit.SECONDS);
            assert stale.get()==0;
        }finally{
            release.countDown();
            imports.close();
        }
        System.out.println("Reference imports passed: two blocked workers, 100 superseded requests, latest delivered");
    }
}
