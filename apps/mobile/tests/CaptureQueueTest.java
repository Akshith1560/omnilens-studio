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
        byte[] photo=new byte[65539];
        new Random(123).nextBytes(photo);
        try{
            CaptureQueue.save(dir,photo,file->{throw new IOException("Publication interrupted");});
            throw new AssertionError();
        }catch(IOException expected){assert expected.getMessage().equals("Publication interrupted");}
        try{
            CaptureQueue.save(dir,null,file->{CaptureQueue.identical(file,null);return "invalid";});
            throw new AssertionError();
        }catch(IOException expected){assert dir.list().length==1;}
        assert "existing".equals(CaptureQueue.save(dir,null,file->{
            assert !CaptureQueue.identical(file,new ByteArrayInputStream(Arrays.copyOf(photo,photo.length-1)));
            assert !CaptureQueue.identical(file,new ByteArrayInputStream(Arrays.copyOf(photo,photo.length+1)));
            byte[] altered=photo.clone();altered[32768]^=1;
            assert !CaptureQueue.identical(file,new ByteArrayInputStream(altered));
            assert CaptureQueue.identical(file,new ByteArrayInputStream(photo){
                public int read(byte[] b,int off,int len){return super.read(b,off,Math.min(71,len));}
            });
            return "existing";
        }));
        assert dir.list().length==0;
        System.out.println("Reconciliation passed: unavailable, truncated, extended, altered and fragmented input");
        System.out.println("Capture recovery passed: process halt, partial file, storage failure, byte equality and cleanup");
    }
}
