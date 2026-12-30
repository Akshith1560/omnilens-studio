package studio.omnilens.engine;

import java.io.*;
import java.nio.file.*;
import java.util.*;

final class ExportQueue {
    static final String[] extensions={"png","jpg","webp"};
    interface Destination { OutputStream open() throws IOException; }

    static int format(File file){
        for(int i=0;i<extensions.length;i++)
            if(file.getName().endsWith("."+extensions[i]))return i;
        return -1;
    }
    // Restore only a generated basename. Delivery checks existence and rejects symlinks.
    static File restore(File dir,String name){
        if(name==null||!name.matches("edit-[0-9]+-[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}[.](png|jpg|webp)"))return null;
        return new File(dir,name);
    }
    static synchronized File[] pending(File dir)throws IOException{
        Files.createDirectories(dir.toPath());
        File[] files=dir.listFiles();
        if(files==null)throw new IOException("Cannot list exports");
        ArrayList<File> ready=new ArrayList<>();
        for(File file:files){
            if(!file.getName().startsWith("edit-")||!Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS))continue;
            if(file.getName().endsWith(".part")){file.delete();continue;}
            if(format(file)>=0&&file.length()>0)ready.add(file);
        }
        Collections.sort(ready);
        return ready.toArray(new File[0]);
    }
    static synchronized File stage(File dir,int format,ExportCheck.Encoder encoder)throws IOException{
        Files.createDirectories(dir.toPath());
        String name="edit-"+System.currentTimeMillis()+"-"+UUID.randomUUID();
        File part=new File(dir,name+".part"),ready=new File(dir,name+"."+extensions[format]);
        try{
            try(FileOutputStream out=new FileOutputStream(part)){
                if(!encoder.encode(out))throw new IOException("Encoding failed");
                out.getFD().sync();
            }
            if(part.length()==0)throw new IOException("Empty export");
            Files.move(part.toPath(),ready.toPath(),StandardCopyOption.ATOMIC_MOVE);
            return ready;
        }finally{part.delete();}
    }
    static synchronized ExportCheck.Result deliver(File file,Destination dest,ExportCheck.Reader reader)throws IOException{
        if(!Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS))throw new IOException("No pending export");
        ExportCheck.Result result=ExportCheck.save(dest.open(),out->Files.copy(file.toPath(),out)>0,reader);
        if(result==ExportCheck.Result.VERIFIED)Files.delete(file.toPath());
        return result;
    }
    static synchronized boolean discard(File file){return file.delete();}
}
