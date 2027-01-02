#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
apk="${1:-../../../target/OmniLens-Studio.apk}"
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
bash "${KOTLIN_HOME:?Set KOTLIN_HOME to Kotlin 2.2.21}/bin/kotlinc" -classpath "$PLATFORM" -Xno-param-assertions -Xno-call-assertions -language-version 2.0 -Xmetadata-version=2.0.0 -jvm-target 1.8 -d "$tmp" ../android/*.kt ./*Test.kt
java -jar "$ECJ" -1.8 -proc:none -classpath "$tmp" -d "$tmp" ../android/ExitTask.java ExitTaskTest.java ../android/NativeFailure.java NativeFailureTest.java AutoShutterTest.java ../android/CaptureQueue.java CaptureQueueTest.java JpegRotationTest.java FramingCoachTest.java PreviewPixelsTest.java ReferenceImportsTest.java OverlayTest.java SmartOutlineTest.java FrameWindowTest.java PreviewMeterTest.java FocusAssistTest.java ExposureStepsTest.java ReferenceLookTest.java EditHistoryTest.java StripRendererTest.java PortraitStripTest.java ../android/ExportCheck.java ExportCheckTest.java ../android/ExportQueue.java ExportQueueTest.java
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.CodecProbeTest
java -ea -cp "$tmp" studio.omnilens.engine.ExitTaskTest
java -ea -cp "$tmp" studio.omnilens.engine.NativeFailureTest
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.ZoomTest
java -ea -cp "$tmp" studio.omnilens.engine.PreviewPixelsTest
java -ea -cp "$tmp" studio.omnilens.engine.ReferenceImportsTest
java -ea -cp "$tmp" studio.omnilens.engine.OverlayTest
java -ea -cp "$tmp" studio.omnilens.engine.FrameWindowTest
java -ea -cp "$tmp" studio.omnilens.engine.PreviewMeterTest
java -ea -cp "$tmp" studio.omnilens.engine.FocusAssistTest
java -ea -cp "$tmp" studio.omnilens.engine.ExposureStepsTest
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.WhiteBalanceTest
java -ea -cp "$tmp" studio.omnilens.engine.ReferenceLookTest
java -ea -cp "$tmp" studio.omnilens.engine.EditHistoryTest
java -ea -cp "$tmp" studio.omnilens.engine.ExportCheckTest
java -ea -cp "$tmp" studio.omnilens.engine.StripRendererTest
java -ea -cp "$tmp" studio.omnilens.engine.PortraitStripTest
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.EvRangeTest
java -ea -cp "$tmp" studio.omnilens.engine.SmartOutlineTest
java -ea -cp "$tmp" studio.omnilens.engine.JpegRotationTest
java -ea -cp "$tmp" studio.omnilens.engine.FramingCoachTest
java -ea -cp "$tmp" studio.omnilens.engine.AutoShutterTest
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.CaptureWaitTest
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.AnalysisPaceTest
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.AngleTargetTest
java -ea -cp "$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.PinImageTest
"$TOOLS/apksigner" verify --verbose "$apk"
bash verify-kotlin.sh "$apk"
"$TOOLS/aapt" dump badging "$apk" > "$tmp/badging"
manifest=../android/AndroidManifest.xml
for key in package versionCode versionName; do
  value=$(grep -oE "$key"'="[^"]+"' "$manifest" | cut -d '"' -f 2)
  test -n "$value"
  if [[ "$key" == package ]]; then key=name; fi
  grep -Fq "$key='$value'" "$tmp/badging"
done
echo "APK package and version match the Studio manifest"
"$TOOLS/zipalign" -c -P 16 4 "$apk"
unzip -tq "$apk"
for license in Apache-2.0 LGPL-2.1; do
  unzip -p "$apk" "assets/$license.txt" | cmp - "/usr/share/common-licenses/$license"
done
unzip -p "$apk" assets/NOTICE.txt > "$tmp/notice"
grep -Fq "MediaPipe Selfie Segmenter" "$tmp/notice"
grep -Fq "rawloader 0.37.2" "$tmp/notice"
grep -Fq "LGPL-2.1-only" "$tmp/notice"
echo "APK license texts and dependency notices verified"
unzip -q "$apk" 'lib/*/*.so' -d "$tmp"
for lib in "$tmp"/lib/*/*.so; do
  readelf -lW "$lib" | awk '$1=="LOAD" {count++; if ($NF!="0x4000" && $NF!="0x10000") bad=1} END {exit (!count || bad)}'
  echo "Aligned: ${lib##*/}"
done
sha256sum "$apk"
queue=(java -ea -cp "$tmp" studio.omnilens.engine.CaptureQueueTest "$tmp/pending")
exitcode=0
"${queue[@]}" interrupt || exitcode=$?
test "$exitcode" -eq 42
"${queue[@]}"
exports=(java -ea -cp "$tmp" studio.omnilens.engine.ExportQueueTest "$tmp/exports")
exitcode=0
"${exports[@]}" interrupt || exitcode=$?
test "$exitcode" -eq 42
"${exports[@]}"
