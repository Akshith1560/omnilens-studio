package studio.omnilens.engine;

enum NativeFailure {
    MEMORY("Low memory • close other apps and retry"),
    LIBRARY("Native library unavailable"),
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
        if(benchmark&&failure==SUBJECT)failure=PROCESS;
        return (benchmark?"4K • ":"Portrait • ")+failure.message;
    }
    static boolean validTime(double ms){return ms>0&&Double.isFinite(ms);}
}
