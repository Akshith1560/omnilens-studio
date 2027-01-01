package studio.omnilens.engine

import java.nio.ByteBuffer

object Develop {
    init { System.loadLibrary("core_engine") }

    // Native-order direct buffers: linear float RGBA, RGBA8 and 1101 control floats.
    @JvmStatic external fun render(
        input: ByteBuffer, output: ByteBuffer, controls: ByteBuffer, w: Int, h: Int
    ): Int
}
