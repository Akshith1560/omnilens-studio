# OmniLens Studio

Phase 1 development build. This repository contains edit contracts and a Rust imaging engine under active verification. The Android engine lab is a device test harness. The production camera, web studio, AI modules and OTA service are pending.

## Android engine lab

Requires ARM64 Android 9+ with Vulkan 1.1 and sufficient buffer capacity. Open a photo with the system picker, adjust exposure, saturation, the Cross LUT or sharpening, then release the slider to render. Compare Original and Edited. Save PNG writes the edited preview to a new location. The preview is limited to 1600 pixels on its longest edge and composites transparency over black. The lab uses Android image decoding. Bayer DNG decoding is currently tested in Rust only.

Select **4K test** to time a 3840 × 2160 image with exposure, contrast, curve, saturation, sharpening, halation, simulated lens blur, color conversion and tetrahedral LUT interpolation. The test preloads the image and measures seven completed dispatches after a warm-up, excluding texture upload, readback and display. Hardware GPUs must finish below 16.6 ms median. The Rust gate accepts CPU adapters only after a validated 4K run, PSNR above 45 dB and a successful 720p readback. This test can consume hundreds of MB. Use a physical phone with sufficient free memory.

## Build and verify

Use Rust stable (tested with 1.101), Node 24 and pnpm 11.25.0. Cargo integration tests require a Vulkan adapter. Mesa lavapipe works for correctness checks.

```sh
pnpm install --frozen-lockfile
pnpm lint && pnpm typecheck && pnpm test
cargo fmt --check && cargo clippy --all-targets -- -D warnings
cargo test --locked -- --nocapture
cargo test --locked --test render benchmark -- --ignored --nocapture
rustup target add wasm32-unknown-unknown aarch64-linux-android
cargo build --locked -p core-engine --target wasm32-unknown-unknown
```

For the Android harness, install JDK 21 (including javap), Kotlin 2.2.21 (kotlinc on PATH), zip, Android NDK r27c, Android build tools 35, platform 35 and Eclipse ECJ 3.39.0. Use absolute paths on Linux x86_64.

```sh
export NDK="$ANDROID_HOME/ndk/27.2.12479018"
export TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export PLATFORM="$ANDROID_HOME/platforms/android-35/android.jar"
export ECJ="$HOME/ecj-3.39.0.jar"
bash packages/core-engine/android/build.sh
```

The build creates target/OmniLens-Engine.apk with an ephemeral test key. Subsequent builds signed with different keys require uninstalling the previous test package. No release credentials are included.

## Engine boundaries

- The native Rust interface exposes Bayer decoding, LUT parsing, wgpu dispatch and tiled RGBA output. Source pixels remain in memory while output tiles are streamed with overlap.
- Android Develop.render submits the profile via JNI. The WASM module exports raw_frame, spline, default_profile, gpu_cube and shader for render.mjs.
- The current optical effects and film curve are approximations. Camera profiles, broad RAW validation, full color management and hardware performance qualification are incomplete.
- See [progress](PROGRESS.md), [handoff](ANTIGRAVITY_HANDOFF.md) and [requirements](SPEC.md).
