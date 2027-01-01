#!/usr/bin/env bash
# Check the exact JVM descriptors expected by core-engine/src/android.rs.
set -euo pipefail
jar=${1:?path to compiled Android jar}
lab=$(java -m jdk.jdeps/com.sun.tools.javap.Main -classpath "$jar" -s -private studio.omnilens.engine.Lab)
develop=$(java -m jdk.jdeps/com.sun.tools.javap.Main -classpath "$jar" -s -private studio.omnilens.engine.Develop)
grep -F 'static' <<<"$lab" | grep -F 'native double process('
grep -F 'descriptor: (Ljava/nio/ByteBuffer;IIFFFF)D' <<<"$lab"
grep -F 'static' <<<"$develop" | grep -F 'native int render('
grep -F 'descriptor: (Ljava/nio/ByteBuffer;Ljava/nio/ByteBuffer;Ljava/nio/ByteBuffer;II)I' <<<"$develop"
