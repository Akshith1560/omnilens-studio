package studio.omnilens.engine;

public class CodecProbeTest {
    public static void main(String[] args){
        int[] input=CodecProbe.pattern(),output=input.clone();
        int w=CodecProbe.WIDTH,h=CodecProbe.HEIGHT;
        for(int i=0;i<256;i++)assert input[w+i]>>>24==i;
        assert CodecProbe.differences(input,output,w,h)==0;
        output[w]^=0xffffff;
        assert CodecProbe.differences(input,output,w,h)==0;
        output[w]^=0x01000000;
        output[0]^=1;
        output[w+128]^=0x100;
        assert CodecProbe.differences(input,output,w,h)==3;
        try{CodecProbe.differences(input,output,h,w);throw new AssertionError();}
        catch(IllegalArgumentException expected){}
        System.out.println("Codec comparator passed: 256 alpha values, hidden RGB, visible differences and dimensions");
    }
}
