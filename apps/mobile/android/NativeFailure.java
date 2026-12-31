package studio.omnilens.engine;

enum NativeFailure {
    MEMORY("Low memory • close other apps and retry"),
    LIBRARY("Native library unavailable"),
    MODEL("Invalid portrait model or mask • check the app version"),
    SUBJECT("No person detected • try a clearer portrait"),
    START("Processing service unavailable"),
    STOPPED("Processing service stopped"),
    TIMEOUT("No response after 60 seconds"),
    TRANSFER("Could not transfer processing data"),
    PROCESS("Processing failed");

    final String message;
    NativeFailure(String message){this.message=message;}

    static String describe(boolean benchmark,String code){
        NativeFailure failure=PROCESS;
        if(code!=null){
            try{failure=valueOf(code);}catch(IllegalArgumentException ignored){}
        }
        if(benchmark&&(failure==SUBJECT||failure==MODEL))failure=PROCESS;
        return (benchmark?"4K • ":"Portrait • ")+failure.message;
    }
    static boolean validTensor(int[] shape,int channels){
        return shape!=null&&shape.length==4&&shape[0]==1&&shape[1]==256&&shape[2]==256&&shape[3]==channels;
    }
    static int maskAlpha(float confidence){
        if(!Float.isFinite(confidence))return -1;
        return Math.max(0,Math.min(255,Math.round(confidence*255)));
    }
    static boolean validTime(double ms){return ms>0&&Double.isFinite(ms);}
}
