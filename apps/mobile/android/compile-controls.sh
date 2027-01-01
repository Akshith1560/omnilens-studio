#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sources=(CameraControls.kt CaptureQueue.kt FramingCoach.kt ../../../packages/core-engine/android/Develop.kt)
if [[ -n "${2:-}" ]]; then
  sources+=(Capture.kt PhotoPublisher.kt Guide.kt Portrait.kt Edition.kt ../../../packages/core-engine/android/Lab.kt -classpath "$2")
fi
kotlinc "${sources[@]}" -jvm-target 1.8 -include-runtime -d "${1:?absolute output jar path}"
