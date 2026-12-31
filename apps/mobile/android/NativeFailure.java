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
    // Rust measure() holds float RGBA on CPU and GPU plus packed output.
    // Reserve one more float frame for upload staging on shared-memory GPUs.
    static final long BENCHMARK_BYTES=3840L*2160*(16+16+4+16);
    static boolean benchmarkFits(boolean lowMemory,long available,long threshold){
        return !lowMemory&&threshold>=0&&available>=threshold&&available-threshold>=BENCHMARK_BYTES;
    }
    static String attemptSummary(long started,String result){
        if(started<=0)return result==null?null:"Earlier result • time unknown\n"+result;
        String time=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,
            java.text.DateFormat.MEDIUM).format(new java.util.Date(started));
        return time+"\n"+(result==null?"No result recorded • check Recent app exits":result);
    }
    static String benchmarkResult(double ms,String failure){
        if(failure!=null)return describe(true,failure);
        // Only the null-buffer JNI benchmark path returns these status codes.
        if(ms==-1)return "4K • GPU initialization failed";
        if(ms==-2)return "4K • GPU benchmark setup failed";
        if(ms==-6)return "4K • Native engine error";
        if(!validTime(ms))return "4K • No valid timing received";
        String time=String.format(java.util.Locale.ROOT,"%.2f",ms);
        if(ms<16.6&&time.equals("16.60"))time="<16.60";
        return "4K median "+time+" ms • "+(ms<16.6?"Pass":"Over budget");
    }
    static boolean validTime(double ms){return ms>0&&Double.isFinite(ms);}
}
