package studio.omnilens.engine;

final class Zoom {
    static float limit(float requested, float hardware) {
        if (!Float.isFinite(requested) || !Float.isFinite(hardware)) return 1f;
        return Math.max(1f, Math.min(2f, Math.min(requested, hardware)));
    }
    // Round crop size up so integer truncation never exceeds the requested magnification.
    static int inset(int length, float ratio) {
        return (length - (int)Math.ceil(length / (double)limit(ratio, 2f))) / 2;
    }
}
