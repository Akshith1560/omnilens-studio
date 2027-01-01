package studio.omnilens.engine;
public class ZoomTest {
    public static void main(String[] args){
        assert Zoom.limit(9,8)==2;
        assert Zoom.limit(1.5f,1.25f)==1.25f;
        assert Zoom.limit(Float.NaN,2)==1;
        assert Zoom.limit(2,Float.NaN)==1;
        assert Zoom.limit(-1,2)==1;
        assert java.util.Arrays.equals(Zoom.presets(Float.NaN),new float[]{1});
        assert java.util.Arrays.equals(Zoom.presets(1.259f),new float[]{1,1.25f});
        assert java.util.Arrays.equals(Zoom.presets(1.5f),new float[]{1,1.5f});
        assert java.util.Arrays.equals(Zoom.presets(12),new float[]{1,1.5f,2});
        for(int i=1000;i<=3000;i++){
            float cap=i/1000f,previous=0;
            for(float z:Zoom.presets(cap)){
                assert z>previous&&z>=1&&z<=cap&&z<=2;
                previous=z;
            }
            assert Math.min(cap,2)-previous<.01001f;
        }
        System.out.println("Zoom presets passed: 2001 hardware limits and invalid capability fallback");
        int checks=0;
        for(int length:new int[]{1,1001,4032,8191})for(int i=0;i<1000;i++){
            float z=Zoom.limit(i/100f,8);
            int inset=Zoom.inset(length,z);
            assert inset>=0;
            assert length/(double)(length-2*inset)<=z;
            checks++;
        }
        System.out.println("Zoom checks passed: 5 boundaries and "+checks+" crop ratios");
    }
}
