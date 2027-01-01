package studio.omnilens.engine;

final class Zoom {
    static float limit(float requested, float hardware) {
        if (!Float.isFinite(requested) || !Float.isFinite(hardware)) return 1f;
        return Math.max(1f, Math.min(2f, Math.min(requested, hardware)));
    }
    // Offer only distinct, attainable presets. Never round a device limit up.
    static float[] presets(float hardware){
        float cap=limit(2f,hardware);
        int hundredths=Math.round(cap*100);
        if(hundredths/100f>cap)hundredths--;
        float last=hundredths/100f;
        if(last<=1f)return new float[]{1f};
        if(last<=1.5f)return new float[]{1f,last};
        return new float[]{1f,1.5f,last};
    }
    // Round crop size up so integer truncation never exceeds the requested magnification.
    static int inset(int length, float ratio) {
        return (length - (int)Math.ceil(length / (double)limit(ratio, 2f))) / 2;
    }
}
