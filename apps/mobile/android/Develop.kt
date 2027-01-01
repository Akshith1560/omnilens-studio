package studio.omnilens.engine

import java.nio.ByteBuffer

object Develop {
    init { System.loadLibrary("core_engine") }

    /** Native-order direct buffers. Linear float RGBA input, RGBA8 output, 1101 control floats. */
    @JvmStatic external fun render(input: ByteBuffer, output: ByteBuffer, controls: ByteBuffer,
                                   w: Int, h: Int): Int
}
