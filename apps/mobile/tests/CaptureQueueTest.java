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
        File first=new File(dir,"OmniLens_1.jpg"),second=new File(dir,"OmniLens_2.jpg");
        Files.write(second.toPath(),photo);
        Files.write(first.toPath(),original);
        File partial=new File(dir,"OmniLens_3.part");
        Files.write(partial.toPath(),original);
        File other=new File(dir,"other.jpg");
        Files.write(other.toPath(),original);
        assert Arrays.equals(CaptureQueue.pending(dir),new File[]{first,second});
        try{
            CaptureQueue.recover(dir,first.getName(),file->{throw new IOException("blocked");});
            throw new AssertionError();
        }catch(IOException expected){assert expected.getMessage().equals("blocked");}
        assert "second".equals(CaptureQueue.recover(dir,second.getName(),file->{
            assert Arrays.equals(photo,Files.readAllBytes(file.toPath()));
            return "second";
        }));
        assert !second.exists()&&first.exists()&&partial.exists()&&other.exists();
        for(String name:new String[]{second.getName(),"../OmniLens_1.jpg","other.jpg",partial.getName()})
            assert CaptureQueue.recover(dir,name,file->{throw new AssertionError();})==null;
        assert "saved".equals(CaptureQueue.recover(dir,first.getName(),restore));
        assert CaptureQueue.pending(dir).length==0;
        Files.delete(partial.toPath());Files.delete(other.toPath());
        File output=Files.createTempDirectory(dir.toPath(),"pictures").toFile();
        for(int failure=0;failure<4;failure++){
            final int mode=failure;
            try{
                CaptureQueue.save(dir,photo,file->{
                    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                    CaptureQueue.copyVerified(file,bytes,()->{
                        if(mode==0)return null;
                        if(mode==1)throw new IOException("read unavailable");
                        byte[] copy=bytes.toByteArray();
                        if(mode==2)copy[copy.length-1]^=1;
                        if(mode==3)copy=Arrays.copyOf(copy,copy.length-1);
                        return new ByteArrayInputStream(copy);
                    });
                    throw new AssertionError("Published before verification");
                });
                throw new AssertionError("Dropped failed save");
            }catch(IOException expected){}
            File[] staged=CaptureQueue.pending(dir);
            assert staged.length==1&&Arrays.equals(Files.readAllBytes(staged[0].toPath()),photo);
            File destination=new File(output,staged[0].getName());
            Files.write(destination.toPath(),original);
            CaptureQueue.Sink legacy=file->CaptureQueue.legacyCopy(file,output).getPath();
            try{
                CaptureQueue.recover(dir,staged[0].getName(),legacy);
                throw new AssertionError("Replaced existing photo");
            }catch(IOException expected){}
            assert Arrays.equals(Files.readAllBytes(destination.toPath()),original);
            Files.delete(destination.toPath());
            if(mode%2==0)Files.write(destination.toPath(),photo);
            assert destination.getPath().equals(CaptureQueue.recover(dir,staged[0].getName(),legacy));
            assert Arrays.equals(Files.readAllBytes(destination.toPath()),photo);
            assert CaptureQueue.pending(dir).length==0;
            Files.delete(destination.toPath());
        }
        Files.delete(output.toPath());
        System.out.println("Verified writes passed: absent, unreadable, altered and short readback, staged retention, collision and retry");
        System.out.println("Selective recovery passed: blocked first photo, exact second photo, stale selection and unrelated files");
        System.out.println("Reconciliation passed: unavailable, truncated, extended, altered and fragmented input");
        System.out.println("Capture recovery passed: process halt, partial file, storage failure, byte equality and cleanup");
    }
}
