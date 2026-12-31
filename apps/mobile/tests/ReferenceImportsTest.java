package studio.omnilens.engine;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ReferenceImportsTest {
    public static void main(String[] args)throws Exception{
        ReferenceImports imports=new ReferenceImports();
        AtomicInteger tries=new AtomicInteger();
        int retry=imports.decode(()->false,edge->{
            if(tries.incrementAndGet()==1){
                assert edge==1024;
                int overlap=imports.decode(()->false,n->{
                    if(n==768)throw new OutOfMemoryError();
                    return n;
                });
                assert overlap==384;
                throw new OutOfMemoryError();
            }
            return edge;
        });
        assert retry==512&&tries.get()==2;
        tries.set(0);
        try{
            imports.decode(()->tries.get()>0,n->{tries.incrementAndGet();throw new OutOfMemoryError();});
            throw new AssertionError();
        }catch(CancellationException expected){assert tries.get()==1;}
        tries.set(0);
        try{
            imports.decode(()->false,n->{tries.incrementAndGet();throw new OutOfMemoryError();});
            throw new AssertionError();
        }catch(OutOfMemoryError expected){assert tries.get()==2;}
        assert imports.decode(()->false,n->n)==1024;
        System.out.println("Reference decode passed: overlap, half-size retries, cancellation and budget recovery");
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
