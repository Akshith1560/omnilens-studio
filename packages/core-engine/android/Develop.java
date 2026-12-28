package studio.omnilens.engine;
import java.nio.ByteBuffer;

public final class Develop {
    static { System.loadLibrary("core_engine"); }
    private Develop() {}
    // Direct native-order buffers. Linear float RGBA input, RGBA8 output, 1101 control floats.
    public static native int render(ByteBuffer input,ByteBuffer output,ByteBuffer controls,int w,int h);
}
