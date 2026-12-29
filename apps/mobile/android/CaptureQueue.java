package studio.omnilens.engine;

import java.io.*;
import java.nio.file.*;
import java.util.*;

final class CaptureQueue {
    // A matching name alone cannot prove that an earlier save completed.
    static boolean identical(File source,InputStream candidate)throws IOException{
        if(candidate==null)throw new IOException("Cannot verify existing photo");
        try(InputStream in=new BufferedInputStream(candidate);
            InputStream expected=new BufferedInputStream(new FileInputStream(source))){
            byte[] block=new byte[32768], other=new byte[32768];
            int count;
            while((count=expected.read(block))!=-1){
                int offset=0;
                while(offset<count){
                    int n=in.read(other,offset,count-offset);
                    if(n<=0)return false;
                    offset+=n;
                }
                for(int i=0;i<count;i++)if(block[i]!=other[i])return false;
            }
            return in.read()==-1;
        }
    }

    interface Sink { String publish(File source) throws IOException; }

    // Serialize recovery and new writes across activity recreations.
    static synchronized String save(File folder, byte[] jpeg, Sink sink) throws IOException {
        Files.createDirectories(folder.toPath());
        File[] stale=folder.listFiles((dir,name)->name.endsWith(".part"));
        if(stale!=null) for(File f:stale) Files.deleteIfExists(f.toPath());
        File ready;
        if(jpeg==null){
            File[] pending=folder.listFiles((dir,name)->name.startsWith("OmniLens_")&&name.endsWith(".jpg"));
            if(pending==null||pending.length==0)return null;
            Arrays.sort(pending);
            ready=pending[0];
        }else{
            if(jpeg.length==0)throw new IOException("Empty capture");
            String id="OmniLens_"+System.currentTimeMillis()+"_"+UUID.randomUUID();
            File temp=new File(folder,id+".part");
            ready=new File(folder,id+".jpg");
            try(FileOutputStream stream=new FileOutputStream(temp)){
                stream.write(jpeg);
                stream.getFD().sync();
            }
            Files.move(temp.toPath(),ready.toPath(),StandardCopyOption.ATOMIC_MOVE);
        }
        String location=sink.publish(ready);
        if(location==null||location.isEmpty())throw new IOException("Missing destination");
        Files.delete(ready.toPath());
        return location;
    }
}
