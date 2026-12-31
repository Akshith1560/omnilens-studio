package studio.omnilens.engine;

public class EditHistoryTest {
    static EditHistory.State state(int i){
        return new EditHistory.State(new int[]{i,50,0,0},2,80,60,1,new double[]{i,1,2,3,4,5});
    }
    public static void main(String[] args){
        int[] defaults={50,50,0,0};
        EditHistory.State zero=new EditHistory.State(defaults,2,0,0,0,null);
        assert !zero.adjustsColor(defaults)&&zero.summary(defaults).isEmpty();
        EditHistory.State blur=new EditHistory.State(defaults,0,100,0,2,null);
        assert !blur.adjustsColor(defaults)&&blur.summary(defaults).equals("Background blur");
        assert state(5).adjustsColor(defaults);
        assert state(5).summary(defaults).equals("Adjustments • Match 60% • Glacier 80% • Cutout");
        System.out.println("Edit summaries passed: zero strength, portrait only and combined edits");
        EditHistory history=new EditHistory();
        history.start(state(0));
        assert !history.canUndo()&&!history.canRedo();
        for(int i=1;i<=70;i++)history.commit(state(i));
        for(int i=69;i>=20;i--)assert history.step(false).same(state(i));
        assert !history.canUndo();
        history.commit(state(20));
        assert history.canRedo();
        assert history.step(true).same(state(21));
        history.commit(state(85));
        assert !history.canRedo();
        assert history.step(false).same(state(21));
        int[] values={10,20,30,40};
        double[] look={10,20,30,40,50,60};
        history.start(new EditHistory.State(values,1,90,70,2,look));
        values[0]=0;look[0]=0;
        assert history.current().reference[0]==10&&history.current().sliders[0]==10;
        assert !history.canUndo()&&!history.canRedo();
        System.out.println("History passed: 50 undos, duplicate suppression, redo, branching, snapshot isolation and photo reset");
    }
}
