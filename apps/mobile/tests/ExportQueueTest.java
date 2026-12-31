package studio.omnilens.engine;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ExportQueueTest {
    public static void main(String[] args)throws Exception{
        assert ExportQueue.caption(false,false).equals("Export copy");
        assert ExportQueue.caption(false,true).equals("Export copy");
        assert ExportQueue.caption(true,false).equals("Export edits");
        assert ExportQueue.caption(true,true).equals("Export edits • original shown for comparison");
        System.out.println("Export captions passed for four edit and comparison states");
        assert ExportQueue.previewSample(-1,10)==0&&ExportQueue.previewSample(1,0)==0;
        for(int edge:new int[]{1,319,320,321,640,641,1600,4096,16384,Integer.MAX_VALUE}){
            int sample=ExportQueue.previewSample(edge,1);
            assert sample==ExportQueue.previewSample(1,edge);
            assert Integer.bitCount(sample)==1&&320L*sample>=edge;
            assert sample==1||160L*sample<edge;
        }
        System.out.println("Recovery thumbnail sampling passed: invalid bounds, 10 edge sizes and both orientations");
        File folder=new File(args[0]);
        byte[] data=new byte[80003];
        new Random(33).nextBytes(data);
        if(args.length>1){
            ExportQueue.stage(folder,0,out->{out.write(data);return true;});
            ExportQueue.stage(folder,1,out->{out.write(1);Runtime.getRuntime().halt(42);return true;});
            throw new AssertionError();
        }
        File[] pending=ExportQueue.pending(folder);
        assert pending.length==1&&folder.list().length==1;
        for(boolean throwsError:new boolean[]{false,true}){
            try{
                ExportQueue.stage(folder,0,out->{
                    out.write(data,0,100);
                    if(throwsError)throw new IOException("Storage full");
                    return false;
                });
                throw new AssertionError();
            }catch(IOException expected){}
            assert folder.list().length==1&&Arrays.equals(data,Files.readAllBytes(pending[0].toPath()));
        }
        System.out.println("Partial staging cleanup passed for IOException and encoder refusal");
        String saved=pending[0].getName();
        assert pending[0].equals(ExportQueue.restore(folder,saved));
        for(String invalid:new String[]{null,"",saved+".part","../"+saved,"edit-1/../../"+saved,"edit-other.png"})
            assert ExportQueue.restore(folder,invalid)==null;
        for(int sdk:new int[]{28,29,30,35}){
            int count=sdk<30?3:4;
            String[] menu=ExportQueue.options(sdk,"800 × 600","4000 × 3000");
            assert menu.length==count*2;
            assert ExportQueue.options(sdk,"800 × 600",null).length==count;
            for(int i=0;i<count;i++){
                assert menu[i].startsWith(ExportQueue.labels[i]+" • 800");
                assert menu[i+count].startsWith(ExportQueue.labels[i]+" • source size 4000");
            }
            assert menu[count-1].startsWith(sdk<30?"WebP lossy":"WebP lossless");
        }
        for(int fmt=0;fmt<4;fmt++){
            File restored=ExportQueue.restore(folder,saved.replace(".png","."+ExportQueue.extensions[fmt]));
            assert ExportQueue.format(restored)==fmt;
        }
        for(int i=0;i<4;i++){
            File f=i==0?pending[0]:ExportQueue.stage(folder,i,out->{out.write(data);return true;});
            assert ExportQueue.format(f)==i;
            try{
                ExportQueue.deliver(f,()->{throw new IOException();},()->null);
                throw new AssertionError();
            }catch(IOException expected){}
            try{
                ExportQueue.deliver(f,()->new OutputStream(){
                    int written;
                    public void write(int value)throws IOException{
                        if(++written>100)throw new IOException("Destination full");
                    }
                },()->{throw new AssertionError();});
                throw new AssertionError();
            }catch(IOException expected){}
            assert Arrays.equals(data,Files.readAllBytes(f.toPath()));
            assert ExportQueue.deliver(f,ByteArrayOutputStream::new,()->null)==ExportCheck.Result.UNREADABLE;
            assert ExportQueue.deliver(f,ByteArrayOutputStream::new,()->new ByteArrayInputStream(new byte[]{1}))==ExportCheck.Result.DIFFERENT;
            assert Arrays.equals(data,Files.readAllBytes(f.toPath()));
            ByteArrayOutputStream target=new ByteArrayOutputStream();
            assert ExportQueue.deliver(f,()->target,()->new ByteArrayInputStream(target.toByteArray()))==ExportCheck.Result.VERIFIED;
            assert !f.exists()&&Arrays.equals(data,target.toByteArray());
        }
        for(int i=0;i<4;i++){
            File staged=ExportQueue.stage(folder,i,out->{out.write(data);return true;});
            byte[] changed=data.clone();
            changed[65536]^=1;
            for(byte[] other:new byte[][]{changed,Arrays.copyOf(data,data.length-1),Arrays.copyOf(data,data.length+1)})
                assert ExportQueue.reconcile(staged,()->new ByteArrayInputStream(other))==ExportCheck.Result.DIFFERENT;
            assert ExportQueue.reconcile(staged,()->null)==ExportCheck.Result.UNREADABLE;
            assert ExportQueue.reconcile(staged,()->new ByteArrayInputStream(data){
                public void close()throws IOException{throw new IOException();}
            })==ExportCheck.Result.UNREADABLE;
            assert Arrays.equals(data,Files.readAllBytes(staged.toPath()));
            assert ExportQueue.reconcile(staged,()->new ByteArrayInputStream(data){
                public int read(byte[] b,int off,int len){return super.read(b,off,Math.min(13,len));}
            })==ExportCheck.Result.VERIFIED;
            assert !staged.exists();
        }
        System.out.println("Saved export comparison passed for four encodings: changed, short, extra, missing, close error and fragmented match");
        for(int i=0;i<4;i++){
            File fresh=ExportQueue.stage(folder,i,out->{out.write(data);return true;});
            File restored=ExportQueue.restore(folder,fresh.getName());
            assert !ExportQueue.cancelNew(restored,20+i);
            assert !ExportQueue.cancelNew(restored,30+i);
            assert !ExportQueue.cancelNew(restored,10+(i+1)%4);
            assert Arrays.equals(data,Files.readAllBytes(fresh.toPath()));
            assert ExportQueue.cancelNew(restored,10+i)&&!fresh.exists();
        }
        System.out.println("Picker cancellation passed: restored fresh copy removed, retry and check retained");
        File file=ExportQueue.stage(folder,0,out->{out.write(data);return true;});
        assert ExportQueue.discard(file)&&!file.exists();
        System.out.println("Export queue passed: process halt, partial cleanup, four encoding choices and SDK menus, unavailable and mismatched output, exact retry and discard");
    }
}
