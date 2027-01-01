#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
out=$(mktemp -d)
trap 'rm -rf -- "$out"' EXIT
java -jar "$ECJ" -1.8 -proc:none -d "$out" ../android/ReferenceLook.java ../android/Filters.java
bash "$KOTLIN_HOME/bin/kotlinc" -language-version 2.0 -jvm-target 1.8 -classpath "$out" -d "$out" ../android/LookSample.kt sampling/*.kt
java -cp "$out:$KOTLIN_HOME/lib/kotlin-stdlib.jar" studio.omnilens.engine.LookSampleTestKt
