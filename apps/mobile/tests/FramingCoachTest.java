package studio.omnilens.engine;
public class FramingCoachTest {
    static int[] box(int x,int y){
        int[] a=new int[96*128];
        for(int i=0;i<100;i++)a[(y+i/10)*96+x+i%10]=1;
        return a;
    }
    public static void main(String[] args){
        for(java.util.Locale locale:new java.util.Locale[]{null,java.util.Locale.US,java.util.Locale.UK,java.util.Locale.FRENCH})
            for(boolean network:new boolean[]{true,false})for(boolean missing:new boolean[]{true,false}){
                boolean eligible=(locale==java.util.Locale.US||locale==java.util.Locale.UK)&&!network&&!missing;
                assert FramingRules.offlineEnglish(locale,network,missing)==eligible;
            }
        System.out.println("Offline voice selection passed: 16 locale, network and installation cases");

        int[] ref=box(40,60);
        int[] large=new int[ref.length],wide=new int[ref.length];
        for(int y=55;y<75;y++)for(int x=35;x<55;x++){
            large[y*96+x]=1;
            if(y>=60&&y<70)wide[y*96+x]=1;
        }
        assert FramingRules.cue(ref,large,96).equals("Move back");
        assert FramingRules.cue(large,ref,96).equals("Move closer");
        assert FramingRules.cue(ref,wide,96).equals("Align outlines");
        assert FramingRules.cue(large,box(60,60),96).equals("Pan right");
        assert FramingRules.cue(ref,ref,96).equals("Hold steady");
        assert FramingRules.cue(ref,box(55,60),96).equals("Pan right");
        assert FramingRules.cue(ref,box(25,60),96).equals("Pan left");
        assert FramingRules.cue(ref,box(40,45),96).equals("Tilt up");
        assert FramingRules.cue(ref,box(40,75),96).equals("Tilt down");
        assert FramingRules.cue(ref,box(42,60),96).equals("Align outlines");
        assert FramingRules.cue(ref,new int[ref.length],96).isEmpty();
        FramingCoach c=new FramingCoach();
        assert !c.shouldSpeak("Pan left",0);
        assert !c.shouldSpeak("Pan left",399);
        assert c.shouldSpeak("Pan left",400);
        assert !c.shouldSpeak("Pan left",8399);
        assert c.shouldSpeak("Pan left",8400);
        assert !c.shouldSpeak("Tilt up",8500);
        assert !c.shouldSpeak("Tilt up",9000);
        assert c.shouldSpeak("Tilt up",10900);
        c.reset();
        assert !c.shouldSpeak("Tilt up",11000);
        assert !c.shouldSpeak("",13000);
        System.out.println("Framing: directions, scale, alignment, sparse edges, stability, pacing and reset passed");
    }
}
