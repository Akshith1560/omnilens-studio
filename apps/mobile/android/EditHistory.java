package studio.omnilens.engine;

import java.util.ArrayList;
import java.util.Arrays;

/** Bounded per-photo recipe history. Never retain a Bitmap here. */
final class EditHistory {
    static final class State {
        final int[] sliders;
        final int filter,strength,match,portrait;
        final double[] reference;
        State(int[] sliders,int filter,int strength,int match,int portrait,double[] reference){
            this.sliders=sliders.clone();this.filter=filter;this.strength=strength;
            this.match=match;this.portrait=portrait;
            this.reference=reference==null?null:reference.clone();
        }
        boolean adjustsColor(int[] defaults){
            return match>0||(filter!=0&&strength>0)||!Arrays.equals(sliders,defaults);
        }
        String summary(int[] defaults){
            ArrayList<String> parts=new ArrayList<>();
            if(!Arrays.equals(sliders,defaults))parts.add("Adjustments");
            if(match>0)parts.add("Match "+match+"%");
            if(filter!=0&&strength>0)parts.add(Filters.names[filter]+" "+strength+"%");
            if(portrait!=0)parts.add(new String[]{"","Cutout","Background blur","Color pop"}[portrait]);
            return String.join(" • ",parts);
        }
        boolean same(State other){
            return Arrays.equals(sliders,other.sliders)&&filter==other.filter&&strength==other.strength
                &&match==other.match&&portrait==other.portrait&&Arrays.equals(reference,other.reference);
        }
    }
    private final ArrayList<State> entries=new ArrayList<>();
    private int cursor=-1;
    void start(State first){entries.clear();cursor=-1;commit(first);}
    State current(){return entries.get(cursor);}
    boolean canUndo(){return cursor>0;}
    boolean canRedo(){return cursor+1<entries.size();}
    void commit(State state){
        if(cursor>=0&&state.same(current()))return;
        entries.subList(cursor+1,entries.size()).clear();
        entries.add(state);
        if(entries.size()>51)entries.remove(0);
        cursor=entries.size()-1;
    }
    State step(boolean forward){
        if(forward?canRedo():canUndo())cursor+=forward?1:-1;
        return current();
    }
}
