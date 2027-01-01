#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
out=$(mktemp -d)
trap 'rm -rf -- "$out"' EXIT
bash "$KOTLIN_HOME/bin/kotlinc" -language-version 2.0 -jvm-target 1.8 -classpath "$out" -d "$out" ../android/LookSample.kt ../android/ReferenceLook.kt ../android/Filters.kt sampling/*.kt
java -cp "$out:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.LookSampleTestKt
java -cp "$out:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.ColorParity
