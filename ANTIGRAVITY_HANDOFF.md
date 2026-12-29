# OmniLens Studio · Resume Phase 7

The Cloud checkout at /workspace/omnilens-studio incorporates GitHub main through cd131fd. The Phase 7 checkpoint is local. Preserve concurrent edits and check git status and remote history before merging. Do not publish incomplete mobile work. Read SPEC.md and PROGRESS.md. Phases 1–6 passed their recorded gates, including the amended software GPU gate. Hardware 4K timing remains unverified.

The previous public test build is /workspace/OmniLens-Studio-0.8.apk, ARM64 versionCode 8, SHA-256 3d9072565d4f85122fa3eb67baa84f420478b875806e2dbb60235944fd34f56a. The previous test certificate was reused. No private key is in the archive.

Use apps/mobile/README.md for build and test commands. Run native Xcode and Android Maestro checks before advancing. The draft mobile verification workflow has not run. Verify 1× default and 2× maximum on Redmi Note 14 5G against stock-camera detail. Confirm original JPEG preservation separately from 1600-pixel PNG previews. Check portrait inference on device after the LiteRT upgrade.

Remaining work includes RAW burst persistence, background interruption tests, fuller mobile studio integration, spatial targets, live validation of voice guidance, device validation of auto-shutter and iOS feature parity. Android is native Java/Rust and the separate Expo client stays unzoomed. Do not enable Phase 8 hourly delivery until Phase 7 passes. The scheduled Cloud task does not deliver content to installed apps.

On the Redmi, select Camera → Pro → Choose reference, return to the viewfinder and tap Auto shot. Check that Cancel auto and backgrounding prevent capture. Verify one shot per arming after matching visible outlines. Android currently compares edges only. The web engine has separate weighted framing metrics. Test both bright and dim scenes before relying on the threshold.

Android 0.5 adds Camera → Pro → Recover pending JPEG. Each tap retries one complete staged photo. Test MediaStore interruption on a physical device. A stop before the private file is committed can still lose a capture. Clearing app data removes pending photos.

Android 0.6 checks MediaStore before retrying. On Android 10+ test interruption after row insertion and after publication before private cleanup. Confirm the retry reuses the same URI and leaves one visible JPEG. A changed file must remain untouched with the staged copy retained. Also test provider-specific name or folder changes, which can prevent matching. The JVM stream tests do not cover Android provider behavior.

For Android 0.7 photograph upright text in portrait, both landscape orientations and upside down. Check the original in Redmi Gallery and the editor, then repeat after pause and resume. Camera2 may rotate pixels or write EXIF. The viewfinder UI remains portrait locked. With no valid orientation reading since resume, capture assumes upright portrait.

Android 0.8: use Camera → Pro → Choose reference, then Pro → Enable voice coach. Verify pan and tilt directions on the Redmi with an asymmetric high-contrast reference. Check repeated cues, cancellation when backgrounded, and the visual-only fallback without an installed offline English voice. Cues compare edge centroids, so textured backgrounds can mislead the coach.

Android 0.9 local test APK /workspace/OmniLens-Studio-0.9.apk (code 9, SHA-256 d3ee4fbdef2fd7b55ce348995dd852b36d9ad889a3bd1e4d840ec1c3a599ff62). Same signer as public 0.8. User reported exits during 4K, AI portrait and import. Shared GPU call suspected, no device logs yet. Preview now uses CPU sRGB approximations. Benchmark and mask inference use :native_jobs. Check logcat for both processes. Test import, slider, comparison, PNG reopen and dimensions, AI portrait on a person, then 4K and subsequent editing even after service failure. Test distance prompts with centered subjects. Confirm phone behavior before release. See PROGRESS.md for automated results.

Latest local build /workspace/OmniLens-Studio-0.10.apk, code 10, SHA-256 7f4f9de4ae98048833b2c0a8b7e87591c11b860cc5b9cb32a091b48566d0d0d9. Run apps/mobile/tests/overlay.yaml and camera.yaml on Android. Test a real public pin.it link and Gallery fallback. Check photo, outline and AI person alignment at 1× and 2×, opacity, clear, unchanged JPEG, filter strength and PNG output. The score still uses full reference edges. Check previous 0.9 crash cases after shared NativeJob extraction. Phase 7 remains open.
