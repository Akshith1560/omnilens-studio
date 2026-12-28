#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${NDK:?set NDK}" "${TOOLS:?set TOOLS}" "${PLATFORM:?path to android.jar}" "${ECJ:?path to ECJ jar}"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android28-clang"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"
export CARGO_TARGET_DIR="$(realpath ../../../target)"
cargo build --locked --target aarch64-linux-android -p core-engine --lib
stage=$(mktemp -d)
mkdir -p "$stage/lib/arm64-v8a" "$stage/classes"
cp "$CARGO_TARGET_DIR/aarch64-linux-android/debug/libcore_engine.so" "$stage/lib/arm64-v8a/"
java -jar "$ECJ" -source 1.8 -target 1.8 -proc:none -classpath "$PLATFORM" -d "$stage/classes" Lab.java
"$TOOLS/aapt" package -f -M AndroidManifest.xml -I "$PLATFORM" -F "$stage/base.apk"
cd "$stage"
"$TOOLS/d8" --lib "$PLATFORM" --min-api 28 --output . classes/studio/omnilens/engine/*.class
zip -q base.apk classes.dex lib/arm64-v8a/libcore_engine.so
"$TOOLS/zipalign" -f 4 base.apk aligned.apk
keytool -genkeypair -keystore test.p12 -storepass android -alias test -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=OmniLens Local Test'
"$TOOLS/apksigner" sign --ks test.p12 --ks-pass pass:android --out "$CARGO_TARGET_DIR/OmniLens-Engine.apk" aligned.apk
"$TOOLS/apksigner" verify --verbose "$CARGO_TARGET_DIR/OmniLens-Engine.apk"
