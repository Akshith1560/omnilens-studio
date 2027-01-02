#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
apk="${1:-../../../target/OmniLens-Studio.apk}"
dump=$(mktemp)
trap 'rm -f "$dump"' EXIT
"$TOOLS/dexdump" -d "$apk" > "$dump"
for module in AnalysisPace JpegRotation Zoom EvRange ReferenceMask CaptureWait WhiteBalance FrameWindow PreviewMeter FocusAssist AngleTarget CodecProbe PreviewPixels DeviceHeat Develop ExposureSteps LookSample StripRenderer Filters EditHistory ReferenceLook AutoShutter FramingCoach OverlayGeometry ReferenceImports PortraitStrip SmartOutline MeterView AngleView PinImage; do
    grep -Eq "Class descriptor.*Lstudio/omnilens/engine/$module;" "$dump"
    grep -Fq "($module.kt)" "$dump"
done
# Until the build packages the Kotlin runtime, reject calls into it.
if grep -E '(invoke-|sget|new-instance).*Lkotlin/' "$dump"; then
    echo "Kotlin runtime required but not packaged" >&2
    exit 1
fi
echo "Kotlin camera classes present and no direct Kotlin runtime calls detected"
