package studio.omnilens.engine;

public class CaptureWaitTest {
    public static void main(String[] args){
        assert CaptureWait.timeoutMs(0)==15000;
        assert CaptureWait.timeoutMs(-1)==15000;
        assert CaptureWait.timeoutMs(125000000)==15125;
        assert CaptureWait.timeoutMs(30000000000L)==45000;
        CaptureWait wait=new CaptureWait();
        assert !wait.waiting()&&!wait.owns(0)&&!wait.finish();
        long old=0;
        for(int i=0;i<1000;i++){
            long token=wait.begin();
            assert wait.waiting()&&wait.owns(token)&&!wait.owns(old);
            try{wait.begin();throw new AssertionError("Overlapping request accepted");}
            catch(IllegalStateException expected){}
            assert wait.owns(token);
            assert wait.finish();
            assert !wait.owns(token)&&!wait.finish();
            old=token;
        }
        System.out.println("Capture wait passed: 1000 request cycles, stale callbacks, duplicate completion and 15–45 s deadlines");
    }
}
