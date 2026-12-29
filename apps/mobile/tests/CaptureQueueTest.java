package studio.omnilens.engine;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class CaptureQueueTest {
    public static void main(String[] args)throws Exception{
        File dir=new File(args[0]);
        byte[] original={-1,-40,1,2,3,-1,-39};
        if(args.length>1){
            CaptureQueue.save(dir,original,file->{Runtime.getRuntime().halt(42);return null;});
            throw new AssertionError();
        }
        Files.write(dir.toPath().resolve("incomplete.part"),new byte[]{1});
        CaptureQueue.Sink restore=file->{
            assert Arrays.equals(original,Files.readAllBytes(file.toPath()));
            return "saved";
        };
        assert "saved".equals(CaptureQueue.save(dir,null,restore));
        assert dir.list().length==0;
        try{
            CaptureQueue.save(dir,original,file->{throw new IOException("disk full");});
            throw new AssertionError();
        }catch(IOException expected){assert expected.getMessage().equals("disk full");}
        assert "saved".equals(CaptureQueue.save(dir,null,restore));
        assert CaptureQueue.save(dir,null,restore)==null;
        assert "saved".equals(CaptureQueue.save(dir,original,restore));
        assert dir.list().length==0;
        System.out.println("Capture recovery passed: process halt, partial file, storage failure, byte equality and cleanup");
    }
}
