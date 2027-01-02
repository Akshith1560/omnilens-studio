#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
apk="${1:-../../../target/OmniLens-Studio.apk}"
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
sources=()
testClasspath="$tmp:$KOTLIN_HOME/lib/kotlin-stdlib.jar"
for file in ../android/*.kt; do
    case "$file" in */NativeJob.kt|*/NativeWorker.kt|*/Portrait.kt) continue ;; esac
    sources+=("$file")
done
bash "${KOTLIN_HOME:?Set KOTLIN_HOME to Kotlin 2.2.21}/bin/kotlinc" -classpath "$PLATFORM" -language-version 2.2 -jvm-target 1.8 -d "$tmp" "${sources[@]}" ./*Test.kt
java -jar "$ECJ" -1.8 -proc:none -classpath "$testClasspath" -d "$tmp" AutoShutterTest.java CaptureQueueTest.java PreviewPixelsTest.java ReferenceImportsTest.java OverlayTest.java SmartOutlineTest.java StripRendererTest.java PortraitStripTest.java ExportQueueTest.java
java -ea -cp "$testClasspath" studio.omnilens.engine.CodecProbeTest
java -ea -cp "$testClasspath" studio.omnilens.engine.ExitTaskTest
java -ea -cp "$testClasspath" studio.omnilens.engine.NativeFailureTest
java -ea -cp "$testClasspath" studio.omnilens.engine.ZoomTest
java -ea -cp "$testClasspath" studio.omnilens.engine.PreviewPixelsTest
java -ea -cp "$testClasspath" studio.omnilens.engine.ReferenceImportsTest
java -ea -cp "$testClasspath" studio.omnilens.engine.OverlayTest
java -ea -cp "$testClasspath" studio.omnilens.engine.FrameWindowTest
java -ea -cp "$testClasspath" studio.omnilens.engine.PreviewMeterTest
java -ea -cp "$testClasspath" studio.omnilens.engine.FocusAssistTest
java -ea -cp "$testClasspath" studio.omnilens.engine.ExposureStepsTest
java -ea -cp "$testClasspath" studio.omnilens.engine.WhiteBalanceTest
java -ea -cp "$testClasspath" studio.omnilens.engine.ReferenceLookTest
java -ea -cp "$testClasspath" studio.omnilens.engine.EditHistoryTest
java -ea -cp "$testClasspath" studio.omnilens.engine.ExportCheckTest
java -ea -cp "$testClasspath" studio.omnilens.engine.StripRendererTest
java -ea -cp "$testClasspath" studio.omnilens.engine.PortraitStripTest
java -ea -cp "$testClasspath" studio.omnilens.engine.EvRangeTest
java -ea -cp "$testClasspath" studio.omnilens.engine.SmartOutlineTest
java -ea -cp "$testClasspath" studio.omnilens.engine.JpegRotationTest
java -ea -cp "$testClasspath" studio.omnilens.engine.FramingCoachTest
java -ea -cp "$testClasspath" studio.omnilens.engine.AutoShutterTest
java -ea -cp "$testClasspath" studio.omnilens.engine.CaptureWaitTest
java -ea -cp "$testClasspath" studio.omnilens.engine.AnalysisPaceTest
java -ea -cp "$testClasspath" studio.omnilens.engine.AngleTargetTest
java -ea -cp "$testClasspath" studio.omnilens.engine.PinImageTest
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
unzip -p "$apk" assets/Kotlin-NOTICE.txt | cmp - "$KOTLIN_HOME/license/NOTICE.txt"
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
queue=(java -ea -cp "$testClasspath" studio.omnilens.engine.CaptureQueueTest "$tmp/pending")
exitcode=0
"${queue[@]}" interrupt || exitcode=$?
test "$exitcode" -eq 42
"${queue[@]}"
exports=(java -ea -cp "$testClasspath" studio.omnilens.engine.ExportQueueTest "$tmp/exports")
exitcode=0
"${exports[@]}" interrupt || exitcode=$?
test "$exitcode" -eq 42
"${exports[@]}"
