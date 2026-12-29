package studio.omnilens.engine;
public class FramingCoachTest {
    static int[] box(int x,int y){
        int[] a=new int[96*128];
        for(int i=0;i<100;i++)a[(y+i/10)*96+x+i%10]=1;
        return a;
    }
    public static void main(String[] args){
        int[] ref=box(40,60);
        assert FramingCoach.cue(ref,ref,96).equals("Hold steady");
        assert FramingCoach.cue(ref,box(55,60),96).equals("Pan right");
        assert FramingCoach.cue(ref,box(25,60),96).equals("Pan left");
        assert FramingCoach.cue(ref,box(40,45),96).equals("Tilt up");
        assert FramingCoach.cue(ref,box(40,75),96).equals("Tilt down");
        assert FramingCoach.cue(ref,box(42,60),96).equals("Align outlines");
        assert FramingCoach.cue(ref,new int[ref.length],96).isEmpty();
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
        System.out.println("Framing: directions, alignment, sparse edges, stability, pacing and reset passed");
    }
}
