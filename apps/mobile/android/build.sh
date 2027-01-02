#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${NDK:?set NDK}" "${TOOLS:?set TOOLS}" "${PLATFORM:?path to android.jar}" "${ECJ:?path to ECJ jar}"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android28-clang"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-z,common-page-size=16384"
export CARGO_TARGET_DIR="$(realpath ../../../target)"
cargo build --profile "${PROFILE:-release}" --locked --target aarch64-linux-android -p core-engine --lib
ml="${MODEL_CACHE:-$CARGO_TARGET_DIR/models}"
r8="${R8_JAR:-$CARGO_TARGET_DIR/r8-8.11.18.jar}"
if [[ ! -f "$r8" ]]; then
    curl -fsSL --retry 3 https://storage.googleapis.com/r8-releases/raw/8.11.18/r8.jar -o "$r8"
fi
echo "6f0c51d85f266ffdd6e428cc384bc83ece01ade6b3a5fbebbb2fefa4858fc78b  $r8" | sha256sum -c -
r8=$(realpath "$r8")
bash models.sh "$ml"
stage=$(mktemp -d)
trap 'rm -rf -- "$stage"' EXIT
export KS_PASS="${KS_PASS:-android}"
mkdir -p "$stage/assets"
cp "$ml/selfie.tflite" "$stage/assets/"
cp /usr/share/common-licenses/Apache-2.0 "$stage/assets/Apache-2.0.txt"
cp /usr/share/common-licenses/LGPL-2.1 "$stage/assets/LGPL-2.1.txt"
cat > "$stage/assets/NOTICE.txt" <<'EOF'
Kotlin standard library 2.2.21, JetBrains and contributors. Apache License 2.0 (assets/Apache-2.0.txt).
MediaPipe Selfie Segmenter and LiteRT 1.4.1, Google and contributors. Apache License 2.0 (assets/Apache-2.0.txt).
rawloader 0.37.2, contributors (https://crates.io/crates/rawloader). GNU Lesser General Public License v2.1 only (LGPL-2.1-only, assets/LGPL-2.1.txt). Statically linked into libcore_engine.so; satisfy LGPL-2.1 relinking and source obligations prior to redistributing binaries.
EOF
cp "$KOTLIN_HOME/license/NOTICE.txt" "$stage/assets/Kotlin-NOTICE.txt"
jars=("$ml/lite/classes.jar" "$ml/lite-api/classes.jar")
mkdir -p "$stage/lib/arm64-v8a" "$stage/classes"
# Retain the symbolized Cargo artifact for crash analysis. Strip only the APK copy.
bin="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
original="$CARGO_TARGET_DIR/aarch64-linux-android/${PROFILE:-release}/libcore_engine.so"
packed="$stage/lib/arm64-v8a/libcore_engine.so"
"$bin/llvm-strip" --strip-unneeded -o "$packed" "$original"
"$bin/llvm-nm" --dynamic --defined-only "$original" > "$stage/original.exports"
"$bin/llvm-nm" --dynamic --defined-only "$packed" > "$stage/packed.exports"
diff -u "$stage/original.exports" "$stage/packed.exports"
for method in Develop_render Lab_process; do
    grep -q " Java_studio_omnilens_engine_${method}$" "$stage/packed.exports"
done
cp "$ml/lite/jni/arm64-v8a/libtensorflowlite_jni.so" "$stage/lib/arm64-v8a/"
bash "${KOTLIN_HOME:?Set KOTLIN_HOME to Kotlin 2.2.21}/bin/kotlinc" -classpath "$PLATFORM:${jars[0]}:${jars[1]}" -language-version 2.2 -jvm-target 1.8 -d "$stage/classes" *.kt *.java
java -jar "$ECJ" -source 1.8 -target 1.8 -proc:none -classpath "$stage/classes:$KOTLIN_HOME/lib/kotlin-stdlib.jar:$PLATFORM:${jars[0]}:${jars[1]}" -d "$stage/classes" *.java
"$TOOLS/aapt" package -f -A "$stage/assets" -M AndroidManifest.xml -I "$PLATFORM" -F "$stage/base.apk"
cd "$stage"
java -cp "$r8" com.android.tools.r8.D8 --release --lib "$PLATFORM" --min-api 28 --output . "$KOTLIN_HOME/lib/kotlin-stdlib.jar" "${jars[@]}" classes/studio/omnilens/engine/*.class
zip -q base.apk classes.dex
zip -0 -q base.apk lib/arm64-v8a/*.so
"$TOOLS/zipalign" -f -P 16 4 base.apk aligned.apk
key="${TEST_KEY:-$stage/test.p12}"
if [[ ! -e "$key" ]]; then
keytool -genkeypair -keystore "$key" -storepass:env KS_PASS -alias test -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=OmniLens Local Test'
fi
"$TOOLS/apksigner" sign --ks "$key" --ks-pass env:KS_PASS --out "$CARGO_TARGET_DIR/OmniLens-Studio.apk" aligned.apk
"$TOOLS/apksigner" verify --verbose "$CARGO_TARGET_DIR/OmniLens-Studio.apk"
