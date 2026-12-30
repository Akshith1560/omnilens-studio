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

    static synchronized File[] pending(File folder)throws IOException{
        Files.createDirectories(folder.toPath());
        File[] files=folder.listFiles(file->file.getName().startsWith("OmniLens_")
            &&file.getName().endsWith(".jpg")&&Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS));
        if(files==null)throw new IOException("Cannot list staged photos");
        Arrays.sort(files);
        return files;
    }

    // Recheck membership after the picker returns. Never substitute another file.
    static synchronized String recover(File folder,String name,Sink sink)throws IOException{
        for(File file:pending(folder)){
            if(file.getName().equals(name))return publish(file,sink);
        }
        return null;
    }

    // Serialize recovery and new writes across activity recreations.
    static synchronized String save(File folder, byte[] jpeg, Sink sink) throws IOException {
        Files.createDirectories(folder.toPath());
        File[] stale=folder.listFiles((dir,name)->name.endsWith(".part"));
        if(stale!=null) for(File f:stale) Files.deleteIfExists(f.toPath());
        File ready;
        if(jpeg==null){
            File[] pending=pending(folder);
            if(pending.length==0)return null;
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
        return publish(ready,sink);
    }

    private static String publish(File ready,Sink sink)throws IOException{
        String location=sink.publish(ready);
        if(location==null||location.isEmpty())throw new IOException("Missing destination");
        Files.delete(ready.toPath());
        return location;
    }
}
