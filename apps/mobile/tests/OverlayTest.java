package studio.omnilens.engine;

import java.io.IOException;
import java.util.HashSet;

public class OverlayTest {
    public static void main(String[] args) throws Exception {
        assert OverlayGeometry.fraction(150,300)==.5f;
        assert OverlayGeometry.fraction(-1,300)==0;
        assert OverlayGeometry.fraction(301,300)==1;
        assert OverlayGeometry.fraction(1,0)==.5f;
        float[][] expectedBounds={{0,0,90,640},{90,0,360,640},{0,0,360,480},{0,480,360,640}};
        float[] rect=new float[4];
        for(OverlayGeometry.Side side:OverlayGeometry.Side.values()){
            side.bounds(side.position(90,480,360,640),360,640,rect);
            assert java.util.Arrays.equals(rect,expectedBounds[side.ordinal()]);
            for(int i=-1;i<=101;i++){
                float t=side.position(i*4,i*7,400,700);
                side.bounds(t,400,700,rect);
                float area=(rect[2]-rect[0])*(rect[3]-rect[1]);
                float part=Math.max(0,Math.min(100,i))/100f;
                assert Math.abs(area-280000*(side.reverse?1-part:part))<1;
            }
        }
        System.out.println("Four reference sides passed at 103 drag positions each");
        OverlayGeometry frame=new OverlayGeometry();
        frame.rotate(-358);
        assert frame.degrees==2;
        frame.settle();
        assert frame.degrees==0;
        frame.rotate(89);
        frame.settle();
        assert frame.degrees==90;
        assert Math.abs(frame.cover(96,128)-4f/3)<1e-6;
        frame.flip();
        assert frame.degrees==-90;
        frame.flip();
        assert frame.degrees==90;
        frame.reset();
        assert frame.degrees==0;
        for(int[] size:new int[][]{{96,128},{1080,1920},{640,640},{1920,1080}}){
            int w=size[0],h=size[1];
            for(int angle=-180;angle<180;angle++){
                frame.reset();frame.rotate(angle);
                double a=Math.toRadians(angle),c=Math.cos(a),s=Math.sin(a);
                double cover=frame.cover(w,h);
                for(int x:new int[]{-w,w})for(int y:new int[]{-h,h}){
                    assert Math.abs(c*x+s*y)/cover<=w+.001;
                    assert Math.abs(c*y-s*x)/cover<=h+.001;
                }
            }
        }
        frame.reset();
        System.out.println("Reference rotation passed: wrap, snap, mirror, reset and 5760 corner checks");
        frame.move(.25f,.75f,.25f,.75f,3);
        assert frame.scale==2&&frame.x==-.25f&&frame.y==-.75f;
        frame.flip();
        assert frame.x==-.75f&&frame.y==-.75f;
        frame.flip();
        assert frame.x==-.25f;
        frame.move(0,0,2,-2,1);
        assert frame.x==0&&frame.y==-1;
        frame.move(.5f,.5f,.5f,.5f,.1f);
        assert frame.scale==1&&frame.x==0&&frame.y==0;
        java.util.Random random=new java.util.Random(13);
        for(int i=0;i<5000;i++){
            frame.move(random.nextFloat(),random.nextFloat(),random.nextFloat(),random.nextFloat(),random.nextFloat()*3);
            if(i%2==0)frame.flip();
            assert frame.scale>=1&&frame.scale<=2;
            assert frame.x<=0&&frame.x>=1-frame.scale;
            assert frame.y<=0&&frame.y>=1-frame.scale;
        }
        frame.reset();
        assert frame.scale==1&&frame.x==0&&frame.y==0;
        System.out.println("Reference pinch, focal point, flip, pan bounds, reset and 5000 transforms passed");
        int[] sample={1,2,3,4,5,6};
        assert java.util.Arrays.equals(OverlayGeometry.mirror(sample,3),new int[]{3,2,1,6,5,4});
        int[] left=FramingCoachTest.box(10,60),center=FramingCoachTest.box(43,60);
        int[] right=OverlayGeometry.mirror(left,96);
        assert FramingCoach.cue(left,center,96).equals("Pan right");
        assert FramingCoach.cue(right,center,96).equals("Pan left");
        assert java.util.Arrays.equals(OverlayGeometry.mirror(right,96),left);
        System.out.println("Split bounds, row reversal, mirror round trip and reversed coaching passed");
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
        int[] base={0x794b7ba8,0xff123456,0xffeeeeee},tile=new int[3];
        for(int selected=0;selected<Filters.names.length;selected++){
            for(int i=0;i<Filters.names.length;i++){
                int[] expectedTile=base.clone();
                Filters.apply(expectedTile,i,i==selected?45:100);
                Filters.thumbnail(base,tile,i,selected,45);
                assert java.util.Arrays.equals(tile,expectedTile);
            }
        }
        assert java.util.Arrays.equals(base,new int[]{0x794b7ba8,0xff123456,0xffeeeeee});
        System.out.println("Filter gallery passed: 169 selected and candidate combinations, immutable base");
        int[] ramp={0x42000000,0x42808080,0x42ffffff};
        Filters.apply(ramp,9,100);
        assert java.util.Arrays.equals(ramp,new int[]{0x42031731,0x42287e9b,0x42e9fff9});
        int[] mid={0xff404040};
        Filters.apply(mid,9,50);
        assert mid[0]==0xff2b4553 : Integer.toHexString(mid[0]);
        int[] half={0xff646464};
        Filters.apply(half,8,50);
        assert half[0]==0xff74695b;
        byte[] payload=new byte[40001];
        new java.util.Random(44).nextBytes(payload);
        java.io.ByteArrayInputStream input=new java.io.ByteArrayInputStream(payload);
        try{PinImage.read(input,payload.length,()->true);throw new AssertionError();}
        catch(java.io.InterruptedIOException cancelled){assert input.available()==payload.length;}
        try{PinImage.read(input,payload.length,()->input.available()<payload.length);throw new AssertionError();}
        catch(java.io.InterruptedIOException cancelled){assert input.available()==payload.length-16384;}
        input.reset();
        assert java.util.Arrays.equals(payload,PinImage.read(input,payload.length,()->false));
        input.reset();
        try{PinImage.read(input,payload.length-1,()->false);throw new AssertionError();}
        catch(IOException tooLarge){assert tooLarge.getMessage().equals("Reference too large");}
        System.out.println("Reference reads passed: pre-cancel, mid-stream cancel, exact limit and overflow");
        assert PinImage.check("https://pin.it/abc").getHost().equals("pin.it");
        assert PinImage.check("https://www.pinterest.com/pin/123/").getPath().equals("/pin/123/");
        assert PinImage.sharedLink("Take a look! 📌\nhttps://pin.it/abc").getPath().equals("/abc");
        assert PinImage.sharedLink("Photo (https://www.pinterest.com/pin/123/).").getPath().equals("/pin/123/");
        for(String invalid:new String[]{"https://pin.it/a https://pin.it/b","No link","http://pin.it/a",
                "https://other.example/?url=https://pin.it/a","https://pin.it/%zz"}){
            try{PinImage.sharedLink(invalid);throw new AssertionError(invalid);}catch(IOException expected){}
        }
        String fallback="<meta name='twitter:image' content='https://i.pinimg.com/f.jpg'>";
        String invalidTag="<meta property='og:image' content='https://outside.example/a'>";
        assert PinImage.preview(invalidTag+fallback).getPath().equals("/f.jpg");
        for(String key:new String[]{"og:image","og:image:secure_url","og:image:url"}){
            String preferred="<meta content='https://i.pinimg.com/p.jpg' property='"+key+"'>";
            assert PinImage.preview(fallback+invalidTag+preferred).getPath().equals("/p.jpg");
        }
        System.out.println("Pin share text, ambiguous links, preview fallback and priority passed");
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
        System.out.println("12 filters, identity, alpha, intensity, Pin metadata and URL restrictions passed");
    }
}
