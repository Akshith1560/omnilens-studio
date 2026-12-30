package studio.omnilens.engine;

import java.io.*;
import java.util.*;

public class ExportCheckTest {
    public static void main(String[] args)throws Exception{
        byte[] data=new byte[98315];
        new Random(32).nextBytes(data);
        ExportCheck.Encoder encode=out->{
            out.write(data[0]&255);
            out.write(data,1,data.length-1);
            return true;
        };
        boolean[] closed={false};
        ByteArrayOutputStream file=new ByteArrayOutputStream(){
            public void close(){closed[0]=true;}
        };
        assert ExportCheck.save(file,encode,()->{
            assert closed[0];
            return new ByteArrayInputStream(file.toByteArray()){
                public int read(byte[] b,int p,int n){return super.read(b,p,Math.min(n,73));}
            };
        })==ExportCheck.Result.VERIFIED;
        for(int delta:new int[]{-1,0,1}){
            byte[] copy=Arrays.copyOf(data,data.length+delta);
            if(delta==0)copy[32768]^=1;
            assert ExportCheck.save(new ByteArrayOutputStream(),encode,()->new ByteArrayInputStream(copy))
                ==ExportCheck.Result.DIFFERENT;
        }
        assert ExportCheck.save(new ByteArrayOutputStream(),encode,()->null)==ExportCheck.Result.UNREADABLE;
        assert ExportCheck.save(new ByteArrayOutputStream(),encode,()->{throw new SecurityException();})
            ==ExportCheck.Result.UNREADABLE;
        for(int mode=0;mode<4;mode++){
            final int m=mode;
            try{
                ExportCheck.save(m==0?null:new ByteArrayOutputStream(){
                    public void close()throws IOException{if(m==3)throw new IOException();}
                },out->{if(m==3)out.write(42);return m!=1;},()->{throw new AssertionError();});
                throw new AssertionError("Reported failed export as saved");
            }catch(IOException expected){}
        }
        System.out.println("Export verification passed: fragmented, altered, short, extended, unavailable, empty, encoding and close failures");
    }
}
