package studio.omnilens.engine;

import java.io.*;
import java.nio.file.*;
import java.util.*;

final class CaptureQueue {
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
