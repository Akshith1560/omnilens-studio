package studio.omnilens.engine;

import java.io.*;
import java.security.*;

final class ExportCheck {
    enum Result { VERIFIED, DIFFERENT, UNREADABLE }
    interface Encoder { boolean encode(OutputStream out)throws IOException; }
    interface Reader { InputStream open()throws IOException; }

    // Keep the encoded photo out of heap while comparing the two streams.
    static Result save(OutputStream destination,Encoder encoder,Reader reader)throws IOException{
        if(destination==null)throw new IOException("Missing destination");
        MessageDigest digest;
        try{digest=MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
        try(DigestOutputStream out=new DigestOutputStream(destination,digest)){
            if(!encoder.encode(out))throw new IOException("Encoding failed");
            out.flush();
        }
        byte[] expected=digest.digest();
        if(MessageDigest.isEqual(expected,digest.digest()))throw new IOException("Empty export");
        try(InputStream input=reader.open()){
            if(input==null)return Result.UNREADABLE;
            byte[] buffer=new byte[32768];
            int n;
            while((n=input.read(buffer))!=-1){
                if(n==0)return Result.UNREADABLE;
                digest.update(buffer,0,n);
            }
            return MessageDigest.isEqual(expected,digest.digest())?Result.VERIFIED:Result.DIFFERENT;
        }catch(IOException|RuntimeException unavailable){
            return Result.UNREADABLE;
        }
    }
}
