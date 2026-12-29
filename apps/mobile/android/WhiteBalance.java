package studio.omnilens.engine;

import java.util.ArrayList;

final class WhiteBalance {
    // Positive IDs follow Camera2 CONTROL_AWB_MODE. Zero restores template defaults.
    static final int DEFAULT=0,LOCK=-1,AUTO=1;
    private static final String[] names={"Automatic","Automatic","Incandescent","Fluorescent",
        "Warm fluorescent","Daylight","Cloudy daylight","Twilight","Shade"};

    static String label(int choice){
        return choice==LOCK?"Lock auto white balance":names[choice];
    }
    static ArrayList<Integer> options(int[] modes,boolean lockAvailable){
        ArrayList<Integer> result=new ArrayList<>();
        result.add(DEFAULT);
        if(modes==null)return result;
        for(int mode:modes){
            if(mode==AUTO&&lockAvailable&&!result.contains(LOCK))result.add(LOCK);
            if(mode>AUTO&&mode<names.length&&!result.contains(mode))result.add(mode);
        }
        return result;
    }
    static int mode(int choice){return choice==LOCK?AUTO:choice;}
}
