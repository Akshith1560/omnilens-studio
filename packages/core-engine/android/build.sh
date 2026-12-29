#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${NDK:?set NDK}" "${TOOLS:?set TOOLS}" "${PLATFORM:?path to android.jar}" "${ECJ:?path to ECJ jar}"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android28-clang"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-z,common-page-size=16384"
export CARGO_TARGET_DIR="$(realpath ../../../target)"
export KS_PASS="${KS_PASS:-android}"

cargo build --locked --release --target aarch64-linux-android -p core-engine --lib

stage="$(mktemp -d)"
trap 'rm -rf -- "$stage"' EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

mkdir -p "$stage/assets" "$stage/lib/arm64-v8a" "$stage/classes"
cp /usr/share/common-licenses/LGPL-2.1 "$stage/assets/LGPL-2.1.txt"
cat > "$stage/assets/NOTICE.txt" <<'EOF'
rawloader 0.37.2, contributors (https://crates.io/crates/rawloader). GNU Lesser General Public License v2.1 only (LGPL-2.1-only, assets/LGPL-2.1.txt). Statically linked into libcore_engine.so; satisfy LGPL-2.1 relinking and source obligations prior to redistributing binaries.
EOF
cp "$CARGO_TARGET_DIR/aarch64-linux-android/release/libcore_engine.so" "$stage/lib/arm64-v8a/"
java -jar "$ECJ" -source 1.8 -target 1.8 -proc:none -classpath "$PLATFORM" -d "$stage/classes" Lab.java Develop.java
"$TOOLS/aapt" package -f -A "$stage/assets" -M AndroidManifest.xml -I "$PLATFORM" -F "$stage/base.apk"
cd "$stage"
"$TOOLS/d8" --release --lib "$PLATFORM" --min-api 28 --output . classes/studio/omnilens/engine/*.class
zip -q base.apk classes.dex
# Keep native .so uncompressed so Android 15 16 KB page alignment works with extractNativeLibs="false".
zip -0 -q base.apk lib/arm64-v8a/libcore_engine.so
"$TOOLS/zipalign" -f -P 16 4 base.apk aligned.apk
keytool -genkeypair -keystore test.p12 -storepass:env KS_PASS -alias test -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=OmniLens Local Test'
"$TOOLS/apksigner" sign --ks test.p12 --ks-pass env:KS_PASS --out "$CARGO_TARGET_DIR/OmniLens-Engine.apk" aligned.apk
"$TOOLS/zipalign" -c -P 16 -v 4 "$CARGO_TARGET_DIR/OmniLens-Engine.apk"
"$TOOLS/apksigner" verify --verbose "$CARGO_TARGET_DIR/OmniLens-Engine.apk"
