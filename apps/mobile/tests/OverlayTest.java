package studio.omnilens.engine;

import java.io.IOException;
import java.util.HashSet;

public class OverlayTest {
    public static void main(String[] args) throws Exception {
        HashSet<Integer> looks=new HashSet<>();
        for(int i=0;i<Filters.names.length;i++){
            int[] pixels={0x794b7ba8};
            Filters.apply(pixels,i,0);
            assert pixels[0]==0x794b7ba8;
            Filters.apply(pixels,i,100);
            assert pixels[0]>>>24==0x79;
            assert looks.add(pixels[0]);
            if(i==4)assert (pixels[0]&255)==(pixels[0]>>16&255);
        }
        int[] half={0xff646464};
        Filters.apply(half,8,50);
        assert half[0]==0xff74695b;
        assert PinImage.check("https://pin.it/abc").getHost().equals("pin.it");
        assert PinImage.check("https://www.pinterest.com/pin/123/").getPath().equals("/pin/123/");
        String url="https://i.pinimg.com/123.jpg?a=1&amp;b=2";
        for(String tag:new String[]{"<meta property='og:image' content='"+url+"'>",
            "<META content=\""+url+"\" property=\"og:image\"/>"}){
            assert PinImage.preview(tag).getQuery().equals("a=1&b=2");
        }
        for(String bad:new String[]{"http://pin.it/a","https://pin.it.example.org/",
            "https://user@pin.it/a","https://example.org","https://pin.it:8888/a","file:///local"}){
            try{PinImage.check(bad);throw new AssertionError(bad);}catch(IOException expected){}
        }
        try{PinImage.preview("<meta property='og:image' content='https://example.org/a'>");throw new AssertionError();}
        catch(IOException expected){}
        System.out.println("8 filters, identity, alpha, intensity, Pin metadata and URL restrictions passed");
    }
}
