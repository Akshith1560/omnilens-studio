#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
apk="${1:-../../../target/OmniLens-Studio.apk}"
dump=$(mktemp)
trap 'rm -f "$dump"' EXIT
"$TOOLS/dexdump" -d "$apk" > "$dump"
for module in AnalysisPace JpegRotation Zoom EvRange ReferenceMask CaptureWait WhiteBalance FrameWindow PreviewMeter FocusAssist AngleTarget CodecProbe PreviewPixels DeviceHeat Develop ExposureSteps LookSample StripRenderer Filters EditHistory ReferenceLook AutoShutter FramingCoach OverlayGeometry ReferenceImports PortraitStrip SmartOutline MeterView AngleView PinImage ExitTask NativeFailure CaptureQueue ExportQueue ExportCheck ExitReport NativeJob NativeWorker Portrait ReferenceView; do
    grep -Eq "Class descriptor.*Lstudio/omnilens/engine/$module;" "$dump"
    grep -Fq "($module.kt)" "$dump"
done
# Every Kotlin class invoked directly by Studio must be present in the installed DEX.
for runtime in kotlin/jvm/internal/Intrinsics kotlin/enums/EnumEntriesKt kotlin/text/StringsKt; do
    grep -Fq "Class descriptor  : 'L$runtime;'" "$dump"
done
awk -F"'" '/Class descriptor/{print $2}' "$dump" | sort -u > "$dump.classes"
trap 'rm -f -- "$dump" "$dump.classes" "$dump.refs"' EXIT
awk '/Class descriptor/{studio=($0 ~ /Lstudio\/omnilens\/engine\//)}
     studio && /invoke-|sget|new-instance/' "$dump" |
    grep -oE 'Lkotlin/[A-Za-z0-9_$/]+;' | sort -u > "$dump.refs"
missing=$(comm -23 "$dump.refs" "$dump.classes")
if [[ -n "$missing" ]]; then
    echo "Missing Kotlin classes: $missing" >&2
    exit 1
fi
echo "Kotlin camera modules and referenced standard library classes present"
