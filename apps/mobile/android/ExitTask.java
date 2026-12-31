package studio.omnilens.engine;

import java.util.Arrays;
import java.nio.charset.StandardCharsets;

// Only fixed tokens are sent to Android or displayed from its exit history.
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
    static String describe(byte[] summary){
        for(ExitTask task:values())if(Arrays.equals(summary,task.token))return task.label;
        return "";
    }
    static ExitTask editor(int request){
        if(request>=10)return EXPORT;
        if(request==4)return COLOR;
        return request==3?CAMERA:PHOTO;
    }
}
