package studio.omnilens.engine;

import java.io.*;
import java.nio.file.*;
import java.util.*;

final class ExportQueue {
    static final String[] extensions={"png","jpg","webp","lossless.webp"};
    static final String[] labels={"PNG","JPEG","WebP lossy","WebP lossless"};
    static String caption(boolean edited,boolean viewingOriginal){
        if(!edited)return "Export copy";
        return viewingOriginal?"Export edits • original shown for comparison":"Export edits";
    }
    static int count(int sdk){return sdk>=30?4:3;}
    static String[] options(int sdk,String preview,String original){
        int count=count(sdk);
        String[] items=new String[count*(original==null?1:2)];
        for(int i=0;i<items.length;i++){
            int format=i%count;
            items[i]=labels[format]+" • "+(i<count?preview:"source size "+original)
                +(format==1?" • white background":"");
        }
        return items;
    }
    // Power-of-two sampling keeps the decoded thumbnail within 320 px on both axes.
    static int previewSample(int width,int height){
        if(width<=0||height<=0)return 0;
        int edge=Math.max(width,height),sample=1;
        while(edge>320L*sample)sample*=2;
        return sample;
    }
    interface Destination { OutputStream open() throws IOException; }

    static int format(File file){
        for(int i=extensions.length-1;i>=0;i--)
            if(file.getName().endsWith("."+extensions[i]))return i;
        return -1;
    }
    // Restore only a generated basename. Delivery checks existence and rejects symlinks.
    static File restore(File dir,String name){
        if(name==null||!name.matches("edit-[0-9]+-[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}[.](png|jpg|webp|lossless[.]webp)"))return null;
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
    // Only remove the private copy after both streams close successfully.
    static synchronized ExportCheck.Result reconcile(File file,ExportCheck.Reader reader)throws IOException{
        if(!Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS)||file.length()==0)
            throw new IOException("No pending export");
        try(InputStream local=new FileInputStream(file);InputStream saved=reader.open()){
            if(saved==null)return ExportCheck.Result.UNREADABLE;
            byte[] a=new byte[32768],b=new byte[a.length];
            int n;
            while((n=local.read(a))!=-1){
                int offset=0;
                while(offset<n){
                    int count=saved.read(b,offset,n-offset);
                    if(count<0)return ExportCheck.Result.DIFFERENT;
                    if(count==0)return ExportCheck.Result.UNREADABLE;
                    offset+=count;
                }
                for(int i=0;i<n;i++)if(a[i]!=b[i])return ExportCheck.Result.DIFFERENT;
            }
            if(saved.read()!=-1)return ExportCheck.Result.DIFFERENT;
        }catch(IOException|RuntimeException unavailable){return ExportCheck.Result.UNREADABLE;}
        Files.delete(file.toPath());
        return ExportCheck.Result.VERIFIED;
    }
    static synchronized boolean cancelNew(File file,int request){
        return file!=null&&request>=10&&request<10+extensions.length
            &&format(file)==request-10&&file.delete();
    }
    static synchronized boolean discard(File file){return file.delete();}
}
