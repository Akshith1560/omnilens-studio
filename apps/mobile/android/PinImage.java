package studio.omnilens.engine;

import java.io.*;
import java.net.*;
import java.util.function.BooleanSupplier;
import javax.net.ssl.HttpsURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;

final class PinImage {
    static URI check(String text) throws IOException {
        URI u=URI.create(text.trim());
        String h=u.getHost();
        if(!"https".equalsIgnoreCase(u.getScheme())||h==null||u.getUserInfo()!=null||
           u.getPort()!=-1||!(h.equals("pin.it")||h.equals("pinterest.com")||
           h.endsWith(".pinterest.com")||h.equals("i.pinimg.com")))throw new IOException("Unsupported link");
        return u;
    }
    static URI preview(String html) throws IOException {
        Matcher tags=Pattern.compile("(?is)<meta\\s+[^>]{1,4096}>").matcher(html);
        Pattern key=Pattern.compile("(?i)\\s(?:property|name)\\s*=\\s*[\"']og:image[\"']");
        Pattern value=Pattern.compile("(?i)\\scontent\\s*=\\s*[\"']([^\"']+)[\"']");
        while(tags.find()){
            String tag=tags.group();
            Matcher src=value.matcher(tag);
            if(key.matcher(tag).find()&&src.find()){
                URI u=check(src.group(1).replace("&amp;","&"));
                if(u.getHost().equals("i.pinimg.com"))return u;
            }
        }
        throw new IOException("No public preview");
    }
    static byte[] read(InputStream input,int limit,BooleanSupplier cancelled) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buf=new byte[16384];
        while(!cancelled.getAsBoolean()){
            int n=input.read(buf);
            if(n<0)return bytes.toByteArray();
            if(n>limit-bytes.size())throw new IOException("Reference too large");
            bytes.write(buf,0,n);
        }
        throw new InterruptedIOException("Import cancelled");
    }
    static byte[] fetch(String text,BooleanSupplier cancelled) throws IOException {
        URI uri=check(text);
        for(int hop=0;hop<7;hop++){
            if(cancelled.getAsBoolean())throw new InterruptedIOException();
            HttpsURLConnection c=(HttpsURLConnection)uri.toURL().openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(5000);c.setReadTimeout(8000);
            try{
                int status=c.getResponseCode();
                if(status>=300&&status<400){
                    String next=c.getHeaderField("Location");
                    if(next==null)throw new IOException();
                    uri=check(uri.resolve(next).toString());
                    continue;
                }
                if(status!=200)throw new IOException();
                boolean image=uri.getHost().equals("i.pinimg.com");
                int limit=image?8388608:2097152;
                byte[] bytes;
                try(InputStream input=c.getInputStream()){
                    bytes=read(input,limit,cancelled);
                }
                if(cancelled.getAsBoolean())throw new InterruptedIOException();
                if(image)return bytes;
                uri=preview(new String(bytes,StandardCharsets.UTF_8));
            }finally{c.disconnect();}
        }
        throw new IOException();
    }
}
