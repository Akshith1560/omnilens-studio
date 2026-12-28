# OmniLens Studio · Antigravity handoff

Work on [GitHub main](https://github.com/Akshith1560/omnilens-studio). The same checkout is at /workspace/omnilens-studio in Cloud. Check for changes before pulling or pushing. The hourly ChatGPT task works in Cloud and cannot see local-only Antigravity changes.

Read SPEC.md and PROGRESS.md, then use README.md for reproducible commands. Preserve the phase order. Phase 0 passed. Phase 1 remains open. Do not claim the consumer APK or OTA service is ready.

## Resume Phase 1

1. Use a Vulkan GPU and run the explicit benchmark command in README.md. The Cloud machine has no /dev/dri and Mesa software Vulkan missed the target. The normal cargo test run skips the dedicated performance test. Record adapter, all seven timings, median, OS and build in PROGRESS.md.
2. Install the engine test APK on an ARM64 Android 9+ Vulkan phone. Verify launch, chart, document picker, image orientation, slider output, reset, before/after, PNG reopening and 4K test. The benchmark uses the same Rust function on Android and desktop. Test GPU loss, low memory and lifecycle changes. Packaging checks alone do not establish runtime behavior.
3. Finish the engine before advancing. The integer Bayer path has a synthetic neutral DNG fixture only. Add real camera fixtures, profile and white point checks, full curves and HSL, calibrated optics, broader golden images and a complete native/WebAssembly render interface. The current preview uses approximate optical and film effects. Profile and reduce buffer allocations.
4. Follow SPEC.md lines 183–205 for remaining gates. The device test harness lives under packages/core-engine/android. Production React Native work remains in Phase 7. Signed delivery of all asset types, version checks, offline fallback, competitor monitoring and tested feature PRs belong to Phase 8. No signing keys are committed.

To resume in this same Cloud session if temporary tools still exist, source /tmp/ev for Android paths and export CARGO_HOME=/tmp/cargo RUSTUP_HOME=/tmp/rust PATH=/tmp/cargo/bin:$PATH. Mesa software tests used VK_DRIVER_FILES=/tmp/mesa/usr/share/vulkan/icd.d/lvp_icd.json and LD_LIBRARY_PATH=/tmp/mesa/usr/lib/x86_64-linux-gnu. Omit these Mesa overrides on hardware.

Cloud artifact: `/workspace/OmniLens-Engine.apk`. SHA-256: `980acca5daf356a42b8f64b0308d0a0d88d991fbfc8e42a0d403711949ba5d6e`. Rebuild from source using README.md.
