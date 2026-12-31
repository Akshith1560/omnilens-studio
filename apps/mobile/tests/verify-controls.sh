#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
bash ../android/compile-controls.sh "$tmp/controls.jar"
java -jar "$ECJ" -1.8 -proc:none -classpath "$tmp/controls.jar" -d "$tmp" *Test.java
java -ea -cp "$tmp:$tmp/controls.jar" studio.omnilens.engine.ZoomTest
java -ea -cp "$tmp:$tmp/controls.jar" studio.omnilens.engine.JpegRotationTest
java -ea -cp "$tmp:$tmp/controls.jar" studio.omnilens.engine.FramingCoachTest
java -ea -cp "$tmp:$tmp/controls.jar" studio.omnilens.engine.AutoShutterTest
queue=(java -ea -cp "$tmp:$tmp/controls.jar" studio.omnilens.engine.CaptureQueueTest "$tmp/pending")
exitcode=0
"${queue[@]}" interrupt || exitcode=$?
test "$exitcode" -eq 42
"${queue[@]}"
