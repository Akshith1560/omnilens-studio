#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
apk="${1:-../../../target/OmniLens-Studio.apk}"
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
bash "${KOTLIN_HOME:?Set KOTLIN_HOME to Kotlin 2.2.21}/bin/kotlinc" -language-version 2.0 -Xmetadata-version=2.0.0 -jvm-target 1.8 -d "$tmp" ../android/*.kt
java -jar "$ECJ" -1.8 -proc:none -classpath "$tmp" -d "$tmp" ../android/CodecProbe.java CodecProbeTest.java ../android/ExitTask.java ExitTaskTest.java ../android/NativeFailure.java NativeFailureTest.java ZoomTest.java ../android/AutoShutter.java AutoShutterTest.java ../android/CaptureQueue.java CaptureQueueTest.java JpegRotationTest.java ../android/FramingCoach.java FramingCoachTest.java ../android/PreviewPixels.java PreviewPixelsTest.java ../android/Filters.java ../android/ReferenceImports.java ReferenceImportsTest.java ../android/PinImage.java OverlayTest.java ../android/OverlayGeometry.java ../android/ReferenceMask.java ../android/SmartOutline.java SmartOutlineTest.java ../android/FrameWindow.java FrameWindowTest.java ../android/PreviewMeter.java PreviewMeterTest.java ../android/FocusAssist.java FocusAssistTest.java ../android/ExposureSteps.java ExposureStepsTest.java ../android/WhiteBalance.java WhiteBalanceTest.java ../android/EvRange.java EvRangeTest.java ../android/ReferenceLook.java ReferenceLookTest.java ../android/EditHistory.java EditHistoryTest.java ../android/StripRenderer.java StripRendererTest.java ../android/PortraitStrip.java PortraitStripTest.java AnalysisPaceTest.java ../android/AngleTarget.java AngleTargetTest.java ../android/CaptureWait.java CaptureWaitTest.java ../android/ExportCheck.java ExportCheckTest.java ../android/ExportQueue.java ExportQueueTest.java
java -ea -cp "$tmp" studio.omnilens.engine.CodecProbeTest
java -ea -cp "$tmp" studio.omnilens.engine.ExitTaskTest
java -ea -cp "$tmp" studio.omnilens.engine.NativeFailureTest
java -ea -cp "$tmp" studio.omnilens.engine.ZoomTest
java -ea -cp "$tmp" studio.omnilens.engine.PreviewPixelsTest
java -ea -cp "$tmp" studio.omnilens.engine.ReferenceImportsTest
java -ea -cp "$tmp" studio.omnilens.engine.OverlayTest
java -ea -cp "$tmp" studio.omnilens.engine.FrameWindowTest
java -ea -cp "$tmp" studio.omnilens.engine.PreviewMeterTest
java -ea -cp "$tmp" studio.omnilens.engine.FocusAssistTest
java -ea -cp "$tmp" studio.omnilens.engine.ExposureStepsTest
java -ea -cp "$tmp" studio.omnilens.engine.WhiteBalanceTest
java -ea -cp "$tmp" studio.omnilens.engine.ReferenceLookTest
java -ea -cp "$tmp" studio.omnilens.engine.EditHistoryTest
java -ea -cp "$tmp" studio.omnilens.engine.ExportCheckTest
java -ea -cp "$tmp" studio.omnilens.engine.StripRendererTest
java -ea -cp "$tmp" studio.omnilens.engine.PortraitStripTest
java -ea -cp "$tmp" studio.omnilens.engine.EvRangeTest
java -ea -cp "$tmp" studio.omnilens.engine.SmartOutlineTest
java -ea -cp "$tmp" studio.omnilens.engine.JpegRotationTest
java -ea -cp "$tmp" studio.omnilens.engine.FramingCoachTest
java -ea -cp "$tmp" studio.omnilens.engine.AutoShutterTest
java -ea -cp "$tmp" studio.omnilens.engine.CaptureWaitTest
java -ea -cp "$tmp" studio.omnilens.engine.AnalysisPaceTest
java -ea -cp "$tmp" studio.omnilens.engine.AngleTargetTest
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
