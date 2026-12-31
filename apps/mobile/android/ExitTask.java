package studio.omnilens.engine;

import java.util.Arrays;
import java.nio.charset.StandardCharsets;

// Only known task labels and numeric build codes are displayed from Android summaries.
enum ExitTask {
    BENCHMARK("4K test"), PORTRAIT("Portrait segmentation"), PHOTO("Open photo"),
    CAMERA("Open camera capture"), COLOR("Open color reference"), EXPORT("Export image");

    final String label;
    private final byte[] token;
    ExitTask(String label){
        this.label=label;
        token=("omnilens-v1/"+name()).getBytes(StandardCharsets.US_ASCII);
    }
    byte[] summary(){return token.clone();}
    byte[] summary(long build){
        if(build<=0)return summary();
        return ("omnilens-v2/"+build+"/"+name()).getBytes(StandardCharsets.US_ASCII);
    }
    static String report(long build,int api,String history,String last){
        String header="OmniLens Studio • Android API "+api;
        if(build>0)header+=" • Installed build "+build;
        return header+"\n\nRecent app exits\n"+history+
            (last==null?"":"\n\nLast 4K attempt\n"+last);
    }
    static String memory(long pssKiB){
        if(pssKiB<=0)return "";
        return " • Last PSS "+(pssKiB<1024?"<1":Long.toString(pssKiB/1024))+" MiB";
    }
    static String describe(byte[] summary){
        if(summary==null||summary.length>128)return "";
        for(ExitTask task:values())if(Arrays.equals(summary,task.token))return task.label;
        String[] fields=new String(summary,StandardCharsets.US_ASCII).split("/",-1);
        if(fields.length!=3||!fields[0].equals("omnilens-v2")||!fields[1].matches("[1-9][0-9]{0,18}"))return "";
        try{
            long build=Long.parseLong(fields[1]);
            return valueOf(fields[2]).label+" (build "+build+")";
        }catch(IllegalArgumentException invalid){return "";}
    }
    static ExitTask editor(int request){
        if(request>=10)return EXPORT;
        if(request==4)return COLOR;
        return request==3?CAMERA:PHOTO;
    }
}
