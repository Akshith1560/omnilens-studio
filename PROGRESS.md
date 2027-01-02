# Phase 0 passed

The ordered gate completed successfully. See [command output](phase0.log).

| Command | Result |
|---|---|
| pnpm lint | PASS, 1 package |
| pnpm typecheck | PASS, 1 package |
| pnpm test | PASS, 16 passed, 0 failed |
| cargo test | PASS, 1 passed, 0 failed |
| cargo fmt --check | PASS |
| cargo clippy --all-targets -- -D warnings | PASS |

Integration coverage includes nested recipe serialization and validation. No device or application integration tests exist yet. See subsequent verification records below.

## Phase 1 initial run — superseded by amended gate

- Native Linux and WASM builds, cargo fmt, strict Clippy, pnpm lint and typecheck passed. 16 TypeScript and 5 Rust tests passed. See [verification output](phase1.log).
- The 67 × 41 reference fixture produced 59.71585 dB versus the >45 dB requirement. Tile seams matched within one byte. Synthetic DNG and C ABI checks passed.
- The dedicated 3840 × 2160 test failed on CPU-backed Vulkan (Mesa llvmpipe). Median 3103.26 ms initially and 1023.65 ms on repeat, both above the 16.6 ms budget. See [repeat benchmark](benchmark.log). No hardware GPU result. No later phase is marked complete.
- Phase 1 Android harness built for ARM64 API 28+. APK v3 signature, ZIP integrity, alignment and native JNI symbol verified. Java compilation emitted two deprecated WindowInsets warnings. No physical device or emulator was available. Android runtime behavior remains unverified.

## Phase 1 ✅ — amended software gate

[Exact output](phase1-amended.log). Vulkan llvmpipe DeviceType::Cpu, median 2182.101 ms at 3840 × 2160, PSNR 59.71585 dB, zero reported shader validation errors, 1280 × 720 readback passed. Hardware GPU timing is unverified and remains strictly <16.6 ms on non-CPU adapters. CPU timing varies substantially with load.

Rust tests 6 passed plus dedicated benchmark 1 passed. TypeScript 16 passed (Turbo cached). Formatting, Clippy, lint, typecheck, Linux, WASM and Android ARM64 builds passed. Both JNI symbols exported. Browser and phone runtime checks remain pending. See [controls](packages/core-engine/PROFILE.md) for approximations.

## Phase 2 ✅ — framing fixture gate

[Workspace run](phase2.log). Lint and strict typecheck 3/3 packages passed. Tests 23 passed (16 schema, 4 framing, 3 AI), no skips. Rust 6 passed, dedicated timing gate recorded separately in Phase 1. Synthetic aligned pair 100%, misaligned 20%, correct shift-left cue. Canny, LAB LUT transfer, URL filtering and hold-to-trigger tests passed. ONNX Runtime WASM executed both pinned models on blank crops with low confidence and finite outputs. Real-person accuracy, Pinterest network availability and live device frame rates remain unverified.

## Phase 3 ✅ — compositor and inference gates

[Logs](phase3.log). All 16 blend modes, masks, transform, transparency and frequency separation passed. Repeated 4000 × 3000 Vulkan compositing ran eight times with zero additional tracked live buffers, textures, groups, commands, pipelines or shader modules after each frame. RSS grew 108 KiB between iterations four and eight. This is a bounded regression check, not proof against every memory leak.

The four pinned image models ran locally on synthetic inputs. LaMa filled a black center with RGBA [139,159,190,255] and kept the unmasked pixel unchanged. Real-ESRGAN produced 512 × 512 from 128 × 128. Depth and cutout returned nonconstant planes. No external generation service was called. The workspace run without MODELS skips six weight-dependent tests. Separate local runs are recorded here and in phase2.log. Provider validation and local mask tests passed. Lint, strict typecheck, cargo fmt, Clippy, WASM and native builds passed. The current mask selector uses connected components and the inference runtime uses WASM CPU. SAM2 and NPU acceleration remain outstanding.

## Phase 4 ✅ — design export gate

Design package ESLint, Prettier and strict tsc passed. Node tests 2 passed, 0 failed, 0 skipped. Playwright Chromium rendered vector and text layers with a foreground overlay. Three slices reconstructed a 301 × 80 canvas byte-for-byte. PNG, JPEG and WebP decoded to the expected size and sample color. The PDF reopened with page widths 100, 100 and 101. No watermark operations. Network font loading and persistent brand storage are implemented but not integration-tested.

## Phase 5 ✅ — lighting, motion and intent gates

Strict tsc, ESLint, formatting and Rust Clippy passed. Four TypeScript tests passed (GGX normals, projection, intent AST and MP4). FFprobe decoded all 12 generated H.264 frames at 64 × 48. GPU layer suite 4 passed including WGSL lighting symmetry and degenerate normal tests, one separate memory regression previously run. Depth is supplied by the Phase 3 model. Local whisper-cli is an optional external dependency. Only transcript compilation was verified, not recorded audio recognition or device AR tracking.

## Phase 6 ✅ — production browser gate

Next.js production webpack build, TypeScript and app lint passed. Playwright Chromium 1 test passed, 0 failed, 0 skipped in 33.14 s with SwiftShader WebGPU. The initial run exposed a missing JSEP runtime module. The fixed setup copies the matching WASM and JS files. The test imports the 64 × 64 DNG fixture, checks exposure pixels, runs depth and cutout using actual local model bytes served by Playwright, draws text behind the cutout and validates a PNG download with zero page or console errors.

The gate covers the primary flow. Live webcam, persistence, batch downloads, remote Pinterest access, microphone and network model fetching were not validated. See apps/studio-web/README.md for limits.

## Phase 7 in progress — Android 0.3

Integrated upstream main through 331ffb8. The mobile client now uses LiteRT 1.4.1 and uncompressed native libraries. ARM64 debug build passed with five Android deprecation warnings. Android v3 signing, matching previous test certificate, ZIP integrity, 16 KB zipalign and both native ELF load alignments passed. Five zoom boundaries and 4,000 crop ratios passed. No device launch, photo quality or 4K phone timing verified.

Expo iOS typecheck passed. Jest 3 passed, 0 failed. Metro exported 601 modules to Hermes. Linux lacks Xcode, an attached Android device and Maestro. Native iOS and Maestro gates remain open. No signed OTA pipeline exists, so no packs were refreshed or published.

## Phase 7 in progress — Android 0.4

Opt-in, one-shot capture uses at least 95% edge intersection over union for 600 ms, at least 64 union pixels and sample gaps no longer than 350 ms. Settings changes, reference changes and pause cancel arming. JVM threshold, timing, sparse-edge, gap, reset and cancellation tests passed along with 4,005 zoom checks. ARM64 debug APK compiled with five warnings. V3 signature, same certificate as 0.3, ZIP integrity, 16 KB archive and both ELF alignment checks passed. Live camera behavior, Maestro and native iOS builds remain unverified. No OTA packs were refreshed or published.

## Phase 7 in progress — Android 0.5

Added a private JPEG queue with file sync, atomic rename and explicit retry. JVM verification halted a writer after staging and recovered the exact bytes in a new process. Partial-file cleanup, simulated disk failure, retry, normal save and empty queue passed. The 4,005 zoom checks and auto-shutter tests passed. ARM64 debug build passed with five warnings, APK v3 signature, ZIP integrity and 16 KB alignment checks passed. Android lifecycle and MediaStore behavior remain unverified on-device. Xcode and Maestro checks remain open. No OTA refresh or publication.

## Phase 7 in progress — Android 0.6

Android 10+ retries now look up the app-owned primary Pictures/OmniLens JPEG, reuse pending entries and compare published files byte-for-byte before clearing staged data. ARM64 debug build succeeded with six warnings. The signature matches 0.5. ZIP integrity, 16 KB alignment, 4,005 zoom checks, auto-shutter and process-halt recovery tests passed. JVM comparisons passed for unavailable, truncated, extended, altered and fragmented input. Live MediaStore, Maestro and native iOS verification remain pending. No publication or OTA refresh.

## Phase 7 in progress — Android 0.7

Rear JPEG requests now account for device angle and sensor mounting, with a 5° margin to prevent flipping near diagonals. ARM64 debug build passed with six warnings. JVM tests passed for 1,440 angle pairs, wraparound, diagonal transitions, unknown readings and resume reset. All 4,005 zoom checks, auto-shutter, recovery and reconciliation tests passed. APK v3 signature matches the 0.6 certificate. Archive and native alignment checks passed. Actual device rotation, MediaStore, Maestro and Xcode checks remain pending. No OTA publication.

## Phase 7 in progress — Android 0.8

Added directional framing prompts and opt-in Android speech using installed offline English voices. JVM fixtures passed for pan, tilt, alignment, sparse outlines, 400 ms stability, cue pacing and reset. Zoom, JPEG rotation, auto-shutter, recovery and reconciliation suites passed. ARM64 debug APK compiled with six deprecation warnings. V3 signature matches 0.7, ZIP integrity and 16 KB alignment passed. Phone speech, live direction accuracy, Maestro and native iOS remain unverified. No OTA refresh or publication.

## Phase 7 ongoing — Android 0.9 local test

Removed unconditional GPU processing from import and edits. Isolated native benchmark and portrait inference with disconnect and timeout handling. Clarified comparison and PNG save feedback. Added centered outline scale cues. ARM64 debug build passed with eight deprecation warnings. JVM checks passed for 1600×1600 identity, grayscale, alpha, film corners, detail, 4,005 zoom checks, 1,440 rotation pairs, framing direction and scale, speech pacing, shutter, capture interruption and reconciliation. V3 signer matches 0.8. ZIP integrity and 16 KB alignment passed. Phone crashes remain unconfirmed after changes. PNG provider writes, service failure recovery, actual benchmark, model inference, Maestro and Xcode still need runtime checks. No OTA or public 0.9 release.

## Phase 7 ongoing — Android 0.10 local test

Eight adjustable Studio filters, camera Overlay menu with local gallery or public Pinterest preview import, photo, outline and isolated LiteRT person cutout plus opacity. ARM64 debug build passed with nine warnings. JVM tests passed for eight distinct looks, identity, intensity, alpha, two Pin metadata layouts, blocked URLs, 4,005 zoom checks, 1600 square preview, 1,440 rotation pairs, framing, auto shot, recovery and reconciliation. V3 signer matches 0.9. ZIP and native alignment passed. Live Pin downloads, Redmi camera and segmentation, previous crash reports, Maestro and Xcode remain unverified. No public release or OTA.

## Phase 7 ongoing — Android 0.11 local test

Added split comparison with draggable divider and horizontal reference mirroring. ARM64 debug build passed with nine deprecation warnings. JVM checks passed for split bounds, row reversal, mirror round trip and reversed pan cues, 4,005 zoom cases, 1,440 rotation pairs, 1600 square preview, eight filters, Pin metadata, URL restrictions, framing, auto shutter, capture recovery and reconciliation. ZIP integrity, 16 KB alignment and V3 signature passed with the 0.10 signer. Device behavior, live imports, previous crash reports, Maestro and Xcode remain unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.12 local test

Visible Outline now uses background Canny extraction on references up to 1024 px. Scoring stays at 96 × 128. ARM64 debug build passed with nine warnings. JVM checks passed for 1024 square thinning, weak edge connectivity, abrupt corners, diagonal, transparency, bounds, 4,005 zoom cases, 1,440 rotation pairs, 1600 square preview, split, mirror, eight filters, Pin parsing, framing, auto shutter, recovery and reconciliation. V3 signer matches 0.11. ZIP integrity and 16 KB alignment passed. Device, live Pinterest, Maestro and Xcode checks pending. No release or OTA.

## Phase 7 ongoing — Android 0.13 local test

Added bounded reference pinch and pan, position lock and reset. Scoring pauses during adjustment and uses the transformed reference on release. ARM64 debug build passed with nine deprecation warnings. JVM checks passed for focal point, pan limits, flip, reset, 5,000 randomized transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, mirror, eight filters, Pin parsing, smart outline, framing, auto shutter, recovery and reconciliation. APK V3 signer matches 0.12. ZIP integrity and 16 KB alignment passed. Live gesture, crash regression, Pinterest, Maestro and Xcode testing pending. No release or OTA refresh.

## Phase 7 ongoing — Android 0.14 local test

Added two-finger reference rotation with quarter-turn snapping and automatic crop for the preview and scoring target. ARM64 debug build passed with nine deprecation warnings. JVM suite passed 5,760 rotated corner checks, angle wrap, snap, mirror, reset, 5,000 transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, eight filters, Pin metadata, smart outline, framing, auto shutter, recovery and reconciliation. V3 signer matches 0.13. ZIP and 16 KB alignment passed. Gesture behavior, live Pin import, prior crashes, Maestro and Xcode remain unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.15 local test

Five aspect guides plus Full preview. Grid, coaching and auto shot use the selected region. ARM64 debug build passed with nine deprecation warnings. JVM suite passed 24 frame layouts, mask symmetry, square boundaries, 5,760 rotation checks, 5,000 transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, eight filters, Pin metadata, smart outline, framing, auto shot, recovery and reconciliation. V3 signer matches 0.14. ZIP integrity and 16 KB alignment passed. Extended Maestro flow remains unrun. Live device, previous crashes, Pinterest and Xcode checks pending. No public release or OTA refresh.

## Phase 7 ongoing — Android 0.16 local test

Added opt-in preview RGB histogram, highlight stripes and shadow dots. ARM64 debug build passed with nine deprecation warnings. JVM tests passed 256 gray levels, channel bins, clipping thresholds, mask exclusion, reset, 24 layouts, 5,760 rotation checks, 5,000 transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, eight filters, Pin parsing, outline, coaching, auto shot, recovery and reconciliation. V3 signer matches 0.15. ZIP integrity and 16 KB alignment passed. RAW calibration, device and prior crash checks, live Pinterest, Maestro and Xcode pending. No release or OTA.

## Phase 7 ongoing — Android 0.17 local test

Added Camera2 manual focus on supported lenses and preview focus peaking. ARM64 debug build passed with nine deprecation warnings. JVM tests passed 404 slider positions, invalid limits, three colors, edges, gradients, exposure priority, frame masks, 256 meter levels, 24 layouts, 5,760 rotation checks, 5,000 transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, eight filters, Pin parsing, outline, coaching, auto shot, recovery and reconciliation. APK V3 signer matches 0.16. ZIP and 16 KB alignment passed. Hardware lens response, prior crashes, live Pinterest, RAW calibration, Maestro and Xcode unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.18 local test

Added independent ISO and shutter selectors with sensor range checks and 1/15 s preview cap. ARM64 debug build passed with nine deprecation warnings. JVM tests passed 48 shutter settings, labels, ISO bounds, frame limits, preview and still durations, 404 focus positions, 256 meter levels, 24 layouts, 5,760 rotation checks, 5,000 transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, eight filters, Pin parsing, outline, coaching, auto shot, recovery and reconciliation. V3 signer matches 0.17. ZIP integrity and 16 KB alignment passed. Actual exposure, previous crashes, live Pinterest, RAW calibration, Maestro and Xcode pending. No public release or OTA refresh.

## Phase 7 ongoing — Android 0.19 local test

Camera2 white balance presets and auto white balance lock. ARM64 debug build passed with nine deprecation warnings. JVM tests passed 512 capability combinations, lock mapping, missing and duplicate modes, 48 shutter settings, 404 focus positions, 256 meter levels, 24 layouts, 5,760 rotation checks, 5,000 transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, eight filters, Pin parsing, outline, coaching, auto shot, recovery and reconciliation. V3 signer matches 0.18. APK ZIP integrity and 16 KB alignment passed. Hardware color response, previous crashes, live Pinterest, RAW calibration, Maestro and Xcode pending. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.20 local test

Device-step EV compensation with ±4 EV cap and zero reset. ARM64 debug build passed with nine deprecation warnings. JVM tests passed 58,208 simulated EV positions, asymmetric limits, third stops, unsupported ranges, 512 white balance combinations, 48 shutter speeds, 404 focus positions, 256 meter levels, 24 layouts, 5,760 rotation checks, 5,000 transforms, 4,005 zoom cases, 1,440 JPEG rotation pairs, 1600 square preview, split, eight filters, Pin parsing, outline, coaching, auto shot, recovery and reconciliation. V3 signer matches 0.19. ZIP and 16 KB alignment passed. Physical testing, prior crashes, live Pinterest, Maestro and Xcode pending. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.21 and iOS guide updates

Local Android capture passes reference CIELAB moments to Studio for adjustable post-capture color transfer. Added gallery color matching, 50-step recipe history, PNG/JPEG/WebP export and transparent import. ARM64 debug build passed with ten deprecation warnings. All verify-android.sh checks passed, including 65,536 identity colors, D65, strength, target color, alpha, 256 ramp values, 50 undos, redo, branching and isolation. APK v3 signer matches 0.20. ZIP integrity and 16 KB alignment passed. iOS client mirror, split divider and five framing guides added. npm run typecheck and npm test passed (1 suite, 5 tests). Maestro flows updated but unrun. Native Xcode, device crashes, live camera, Pinterest, export fidelity and native iOS behavior remain unverified. No release or signed OTA refresh.

## Phase 7 ongoing — Android 0.22 local test

Added memory-checked source-size PNG rendering up to 16 MP for non-portrait edits. ARM64 debug build passed with ten deprecation warnings. JVM strip output matched whole-frame edits pixel for pixel on 4096×65, 1024×512, 1×256 and 3840×2160 fixtures. Allocation limits and all verify-android.sh regression suites passed. V3 signer matches 0.21. ZIP integrity and 16 KB alignment passed. Actual Android decode, memory usage, PNG save and reopen, previous crashes, live imports, Maestro and native Xcode remain unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.23 local test

Added source-size JPEG and WebP for eligible non-portrait edits. ARM64 debug build passed with ten deprecation warnings. JVM tests passed 65,536 JPEG white matte combinations, strip boundary isolation and additional WebP memory checks. Strip output matched full rendering before compression for 4096×65, 1024×512, 1×256 and 3840×2160. All verify-android.sh regression tests, V3 signature, ZIP and 16 KB alignment passed. Signer matches 0.22. Device encoders, peak memory, previous crashes, live Pinterest, Maestro and Xcode remain unverified. No public release or OTA refresh.

## Phase 7 ongoing — Android 0.24 local test

Added source-size portrait cutout, blur and color pop using the preview mask and bounded strips. ARM64 debug build passed with ten deprecation warnings. JVM synthetic portrait tests passed 3,151,872 output pixel comparisons across three modes and two backing options, including partial alpha and strip boundaries. All verify-android.sh checks passed. V3 signer matches 0.23. ZIP integrity and 16 KB alignment passed. Device segmentation, encode and reopen, peak memory, prior crashes, live Pinterest, Maestro and Xcode still pending. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.25 local test

Added thermal-aware camera sampling and reused live edge buffers. Severe heat disarms auto shot, pauses analysis and blocks starting Studio portrait inference, 4K tests and source-size exports. ARM64 debug build passed with ten deprecation warnings. JVM timing tests passed unknown status, seven thermal levels, future severe levels and single-shot pacing at each active delay. All verify-android.sh regressions, ZIP integrity, 16 KB alignment and V3 signing passed. Signer matches 0.24. No measured device FPS or thermal transition data. Prior crashes, live Pinterest, Maestro and native Xcode checks remain open. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.26 local test

Local Android 11+ process exit history and smaller Rust packaging. ARM64 debug build passed with ten deprecation warnings. APK size fell from 27,218,684 to 14,799,612 bytes. All three defined dynamic exports matched 0.25, including both JNI methods. All verify-android.sh regression tests passed, V3 signer matched 0.25, ZIP and 16 KB alignment passed. Diagnostics Maestro flow added but unrun. Device exit reporting, previous crashes, live imports, native iOS and Maestro remain unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.27 local test

Added a session-local orientation target using the rear camera axis and rotation vector. ARM64 debug build passed with ten deprecation warnings. JVM tests passed 361 headings, wraparound, pitch, roll, pin isolation and clear. All verify-android.sh regressions passed. APK V3 signer matches 0.26. ZIP integrity and 16 KB alignment passed. Sensor drift and direction, prior crashes, live imports, native Xcode and Maestro remain unverified. World-space tracking remains outstanding. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.28 local test

Pinned Auto shot now checks fresh angle alignment throughout the framing hold. Added a system focus cue and floored the score display so 94.9% cannot display as 95%. ARM64 debug build passed with ten deprecation warnings. JVM tests passed missing, stale, future and off-angle cases, repeat hold, single capture and score boundaries. Existing shutter, thermal pacing, 361 angle headings and all other verify-android.sh regressions passed. V3 signer matches 0.27. ZIP and 16 KB alignment passed. Physical sensor timing, sound, previous crashes, live imports, Maestro and Xcode remain unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.29 local test

Added a final JPEG queue check on camera close, per-request ownership and a timeout that restarts the camera if no image arrives. ARM64 debug build passed with ten deprecation warnings. JVM checks passed 1,000 request cycles, stale callback rejection, duplicate completion, 15–45 s deadlines, capture recovery and reconciliation. All verify-android.sh regressions passed. V3 signer matches 0.28. ZIP and 16 KB alignment passed. Device interruption timing, earlier crashes, live Pinterest, Maestro and Xcode remain unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.30 local test

Added selective staged JPEG recovery. ARM64 debug build passed with ten deprecation warnings. JVM tests passed blocked first save, exact second-photo recovery, stale selection, unrelated file exclusion, interrupted writes, process halt and reconciliation. All verify-android.sh regressions passed. V3 signer matches 0.29. ZIP integrity and 16 KB alignment passed. Physical MediaStore, prior crashes, live Pinterest, Maestro and Xcode remain unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.31 local test

Added byte verification before MediaStore publication and Android 9 same-name file reconciliation. ARM64 debug build passed with ten deprecation warnings. JVM tests passed absent, unreadable, altered and truncated readback, staged retention, collision protection and successful retry. All verify-android.sh regressions passed, including selective recovery and process interruption. V3 signer matches 0.30. ZIP integrity and 16 KB alignment passed. Android provider behavior, save latency, prior crashes, live imports, Maestro and Xcode remain unverified. No public release or OTA refresh.

## Phase 7 ongoing — Android 0.32 local test

Streaming readback verification for PNG, JPEG and WebP exports. ARM64 debug build passed with ten deprecation warnings. JVM checks passed fragmented reads, altered, truncated, extended, unavailable and empty streams, encoding failure and close failure. All verify-android.sh regressions passed. V3 signer matches 0.31. ZIP integrity and 16 KB alignment passed. Android document providers, save latency, prior crashes, live imports, Maestro and Xcode remain unverified. No public release or OTA refresh.

## Phase 7 ongoing — Android 0.33 local test

Added private staged PNG, JPEG and WebP export retries. ARM64 debug build passed with ten deprecation warnings. JVM tests passed process halt and restart, partial cleanup, three format identifiers, unavailable and mismatched output, byte-exact retry and discard. All verify-android.sh regressions passed. V3 signer matches 0.32. ZIP integrity and 16 KB alignment passed. Device storage, codecs, provider behavior, prior crashes, live imports, Maestro and Xcode remain unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.34 local test

Saved pending export retry selection across Activity recreation and checked picker format on return. ARM64 debug build passed with 10 warnings. verify-android.sh passed including JVM restoration of generated filenames across all three extensions and rejection of six invalid inputs. ZIP and native alignment passed, v3 signer matches 0.33. Android lifecycle and prior crashes still need device tests. No release or OTA refresh.

## Phase 7 ongoing — Android 0.35 local test

Added temporary original-left and edited-right drag comparison. Reuse decoded ARGB_8888 software previews to avoid a redundant bitmap allocation. ARM64 debug build passed with 10 warnings. verify-android.sh passed including three divider coordinate assertions, recovery and export tests. ZIP integrity and native alignment passed. V3 signer matches 0.34. No device gesture or crash verification, publication or OTA refresh.

## Phase 7 ongoing — Android 0.36 local test

Separated portrait subject detection failures from service, library, transfer, processing, timeout and memory errors. Reject nonfinite and nonpositive 4K times. ARM64 debug build passed with 11 warnings. verify-android.sh passed including eight failure categories, unknown and absent codes, five invalid timings and 16.6 ms validity. ZIP integrity and native alignment passed. V3 signer matches 0.35. Android service behavior, actual GPU timing and reported crashes remain unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.37 local test

Removed redundant import render and guarded photo delivery after editor closure. Retry decode once after OutOfMemoryError. ARM64 debug build passed with 11 warnings. verify-android.sh passed including simulated memory failure, repeated failure and I/O error for photos and color references. ZIP integrity and native alignment passed. V3 signer matches 0.36. Actual Android memory pressure and crashes remain unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.38 local test

Added Cyanotype, Ember, Violet dusk and Silver print gradient maps and live strength preview on the original photo. ARM64 debug build passed with 11 warnings. verify-android.sh passed including 12 filters, alpha, zero intensity, Cyanotype anchors and interpolation, strip parity and recovery tests. ZIP integrity and native alignment passed. V3 signer matches 0.37. Device UI and prior crashes unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.39 local test

Added four camera split reference directions. ARM64 debug build passed with 11 warnings. verify-android.sh passed, including 103 positions per side (412 total), asymmetric clip rectangles, zoom and recovery checks. ZIP integrity and native alignment passed. V3 signer matches 0.38. Physical camera interaction and prior crashes remain unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.40 local test

Added AI silhouette and moved person cutout composition off the UI thread. ARM64 debug build completed with 11 warnings. verify-android.sh reached final export queue pass. Synthetic solid, empty, threshold, cropped edge and vertical mask tests passed. APK version 40, V3 signature, ZIP and native alignment verified. Signer matches 0.39. No device verification, publication or OTA refresh.

## Phase 7 ongoing — Android 0.41 local test

Added six line presets for Outline and AI silhouette. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0, including synthetic transparency and border isolation checks across all six presets. APK version 41, V3 signature, ZIP integrity and native alignment verified. Signer matches 0.40. Camera UI and earlier crashes remain unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.42 local test

Reuse one successful person mask in memory across AI guide and ink changes. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including JVM reuse, null retry, replacement, stale response and clear cases. APK version 42, V3 signature, ZIP integrity and native alignment verified. Signer matches 0.41. Actual device speed and previous crashes unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.43 local test

AI guides share pending person detection for the same reference. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 100 simulated pending switches, cancellation, duplicate and stale delivery, failed detection retry and reset. Verified APK version 43, V3 signature matching 0.42, ZIP integrity and native alignment. No device verification, publication or OTA refresh.

## Phase 7 ongoing — Android 0.44 local test

Added reference import cancellation and prevented duplicate overlay menus on completion. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including simulated cancellation before read and mid-stream, exact byte limit and overflow. Verified version 44, V3 signer matching 0.43, ZIP integrity and native alignment. Live Android and Pinterest behavior unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.45 local test

Separated camera imports from guide rendering with two import workers and one pending slot. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including two simulated blocked workers, 100 superseded requests and successful latest delivery. Verified version 45, V3 signer matching 0.44, ZIP integrity and native alignment. Live providers, Android memory use and earlier crashes remain unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.46 local test

Bounded overlapping camera reference decodes and recycled obsolete results. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including simulated overlapping decodes, 512 and 384 pixel retries, cancellation, repeated failure and restored 1024 pixel limit. Verified version 46, V3 signer matching 0.45, ZIP integrity and native alignment. Actual Android memory use and previous crashes unverified. No release or OTA refresh.

## Phase 7 ongoing — Android 0.47 local test

Added captioned Pinterest paste and preview metadata fallback. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including multiline share text, malformed and ambiguous links, unsupported preview hosts, fallback and Open Graph priority. APK version 47, V3 signer matching 0.46, ZIP integrity and native alignment verified. No live provider or device verification, release or OTA refresh.

## Phase 7 ongoing — integrated 0.48 test build

Local integration/android-0.48 merge 338331a includes Android 29a702a and origin/main f06544a (39 local and 9 incoming commits). Both ancestors verified. No main branch rewritten. ARM64 debug build completed with 11 warnings. verify-android.sh exited 0 including both packaged license texts and dependency notice assertions, ZIP, native alignment and recovery tests. V3 signer matches 0.47. Web ESLint, TypeScript and WINDROSE syntax passed. Chromium on localhost passed four worlds, keyboard wrap and kit addition. Studio Playwright initially failed its console check on a 404. Added public/favicon.ico, confirmed HTTP 200 and reran with MODELS=/tmp on the existing Next production build. RAW → WebGPU → depth → cutout → type → PNG passed 1/1 in 32.896 s. No fresh Next build or device verification. No publication or signed OTA refresh.

## Phase 7 ongoing — 0.48 integration verification

No runtime changes. Reverified the existing 0.48 APK with verify-android.sh (exit 0), including new manifest package/version comparison. The isolated comparison rejected 0.47. Updated three stale Maestro flows and added native-jobs.yaml. Five YAML files parsed successfully, no device execution. Fresh Next 16.5.3 production webpack build passed, 3/3 static pages. Chromium Playwright with MODELS=/tmp passed RAW → WebGPU → depth → cutout → type → PNG, 1/1 in 56.593 s. Generated webpack cache moved to temporary storage. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.49 local test

Added Android 11+ exit task labels for 4K, portrait segmentation, opening photos, camera captures, color references and image export. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including six bounded tokens, unknown data rejection and editor routing. Version 49, ZIP, dependency notices, native alignment and V3 signer matching 0.48 verified. Device exit history and previous crashes unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.50 local test

Added numeric build codes to exit task summaries and displayed available Android PSS samples. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including legacy and versioned task decoding, malformed input rejection and memory unit tests. APK version 50, ZIP, dependency notices, native alignment and V3 signer matching 0.49 verified. No physical crash verification, publication or OTA refresh.

## Phase 7 ongoing — Android 0.51 local test

Editor preview uses strip rendering for adjustments and portrait effects on a single output bitmap. ARM64 debug build passed with 11 warnings. Corrected a duplicate test variable and reran verify-android.sh successfully. JVM filtered color pop matched the full-frame calculation at all 2,560,000 pixels. Largest individual row buffer was 264,000 ints. Existing portrait suite passed 3,151,872 output pixels. Version 51, ZIP, notices, alignment and V3 signer matching 0.50 verified. No phone memory or crash verification, publication or OTA refresh.

## Phase 7 ongoing — Android 0.52 local test

Reused strip buffers per adjustment render in preview and source-size export. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0. JVM tests verified buffer identity and exact full-frame parity at 4096×129 with Detail at 0 and 100, including a one-row tail. 3840×2160 parity and the 1600 square portrait test passed. APK version 52, ZIP, notices, native alignment and V3 signer matching 0.51 verified. No device profiling, publication or OTA refresh.

## Phase 7 ongoing — Android 0.53 local test

Added Android 11+ lossless WebP for preview and eligible source-size exports. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0. JVM tests covered SDK 28, 29, 30 and 35 menus, restoration, byte-exact retry and discard across four encoding choices using synthetic bytes. APK version 53, ZIP, license notices, alignment and V3 signer matching 0.52 verified. Actual codec and device tests pending. No release or OTA refresh.

## Phase 7 ongoing — Android 0.54 local test

Added an in-memory PNG and lossless WebP diagnostic sharing the Android export encoder. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0. JVM comparator covered 256 alpha levels, hidden RGB, visible changes and dimension mismatches. Parsed six Maestro steps without device execution. Version 54, ZIP, notices, native alignment and V3 signer matching 0.53 verified. No Android codec results, publication or OTA refresh.

## Phase 7 ongoing — Android 0.55 local test

Added read-only comparison of a selected saved file against a pending export using two 32 KiB buffers. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0. Synthetic tests passed altered, truncated, extended, unavailable, failed-close and fragmented matching streams for all four encoding choices. APK version 55, ZIP, notices, native alignment and V3 signer matching 0.54 verified. Device and storage providers unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.56 local test

Added on-demand recovery thumbnails, dimensions and discard confirmation. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including invalid bounds, 10 edge sizes in both orientations, and all four export recovery paths. Version 56, ZIP, license notices, native alignment and V3 signer matching 0.55 verified. Actual thumbnail rendering and dialogs remain untested on Android. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.57 local test

Stage encoded exports before opening the system picker and restore the staged filename instead of retaining a rendered bitmap. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0. JVM tests covered all four encoding IDs, fresh cancellation, retry and check retention, mismatched requests and queue restart. Version 57, ZIP, license notices, native alignment and V3 signer matching 0.56 verified. Android picker lifecycle and memory behavior unverified. No publication or OTA refresh.

## Phase 7 ongoing — Android 0.58 local test

Pending exports shows total recovery size. Encoding errors distinguish low memory and report usable local storage on other failures. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including partial staging cleanup after IOException or encoder refusal and byte-identical recovery after simulated mid-write failure for four format IDs. Verified version 58, ZIP integrity, notices, native alignment and V3 signer matching 0.57. Device behavior remains unverified. No release or OTA.

## Phase 7 ongoing — Android 0.59 local test

Open Photo caps the long edge at 800 px on low-RAM devices or under Android memory pressure, otherwise 1600 px. Temporary conversion and reference bitmaps are released after use. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0. JVM tests covered both memory states, photo and reference limits, one half-size retry on allocation failure and no retry on I/O errors. Version 59, ZIP integrity, notices, native alignment and V3 signer matching 0.58 verified. Redmi crash resolution unconfirmed. No release or OTA.

## Phase 7 ongoing — Android 0.60 local test

Portrait checks tensor count, type and shape before inference and rejects nonfinite mask values. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including nine error categories, malformed tensor shapes and invalid confidence values. Inspected the APK model FlatBuffer directly and confirmed one FLOAT32 input [1,256,256,3] and one FLOAT32 output [1,256,256,1]. Verified code 60, ZIP integrity, notices, native alignment and V3 signer matching 0.59. No device inference or crash resolution confirmed. No publication or OTA.

## Phase 7 ongoing — Android 0.61 local test

Before loading the GPU engine the worker checks Android lowMemory and requires 431,308,800 bytes above the system threshold for estimated frame, upload and output buffers. Skips report low memory without recording a timing. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including seven memory boundary and pressure cases. Verified version 61, ZIP integrity, notices, native alignment and V3 signer matching 0.60. No hardware timing or device crash evidence collected. No publication or OTA.

## Phase 7 ongoing — Android 0.62 local test

Studio diagnostics retains the last 4K callback result locally. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including JNI errors -1/-2/-6, invalid timings, all nine service failure codes and the strict 16.6 ms boundary. Verified code 62, ZIP integrity, notices, native alignment and V3 signer matching 0.61. UI persistence and GPU behavior require device checks. No publication or OTA.

## Phase 7 ongoing — Android 0.63 local test

Record 4K start time and clear previous timing in one background preference commit before binding. Studio diagnostics now offers Last 4K attempt. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including five JVM summary states (empty, legacy, interrupted, completed, skipped). Verified version 63, ZIP integrity, notices, native alignment and V3 signer matching 0.62. Process death and UI persistence require device verification. No release or OTA.

## Phase 7 ongoing — Android 0.64 local test

Recent app exits combines build and Android API metadata, available exit history and the last 4K attempt. Share text opens the Android chooser on request. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including missing history, build metadata and interrupted attempt formatting. Verified version 64, ZIP integrity, notices, native alignment and V3 signer matching 0.63. Android chooser and crash behavior remain unverified. No release or OTA.

## Phase 7 ongoing — Android 0.65 local test

Skip zero-strength filter processing and compare rendered preview bitmaps on the worker. Show original explains unchanged previews. Active edits include filter strength and portrait mode. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including zero-strength, portrait-only and combined recipe summaries. Verified version 65, ZIP integrity, notices, native alignment and V3 signer matching 0.64. Bitmap equality, accessibility and UI behavior need Android testing. No release or OTA.

## Phase 7 ongoing — Android 0.66 local test

Export shows the rendered preview and explains that Show original only changes the comparison view. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including four export caption states. Verified version 66, ZIP integrity, notices, native alignment and V3 signer matching 0.65. Updated the Undo assertion and comparison flow in studio.yaml. Parsed 19 steps with PyYAML. Maestro execution and device rendering remain pending. No release or OTA.

## Phase 7 ongoing — Android 0.67 local test

Filter thumbnails now use the renderer's adjustments and color matching before applying a replacement filter. Portrait effects follow Apply. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 12 replacement cases covering sharpening, reference matching and three strengths. Verified version 67, ZIP integrity, notices, native alignment and V3 signer matching 0.66. UI responsiveness and appearance require device checks. No release or OTA.

## Phase 7 ongoing — Android 0.68 local test

Filter scaling, reference matching and strength processing run on the editor worker. The picker keeps one active render and the latest requested strength. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 100 rapid queue updates, return to the initial strength, dismissal and 12 thumbnail replacement cases. Verified version 68, ZIP integrity, notices, native alignment and V3 signer matching 0.67. No device frame timing or UI lifecycle verification. No release or OTA.

## Phase 7 ongoing — Android 0.69 local test

Without filter previews the adjusted base. With filter restores the slider strength. Dismissed previews check cancellation before preparation and filtering. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 100 rapid updates, comparison restoration, dismissal and 12 replacement cases. Verified version 69, ZIP integrity, notices, native alignment and V3 signer matching 0.68. Parsed 22 Maestro studio steps via PyYAML. Device execution pending. No publication or OTA.

## Phase 7 ongoing — Android 0.70 local test

Filters now generates 13 photo thumbnails including None on the editor worker. Current selection retains strength, alternatives use 100%. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 169 selected and candidate combinations and unchanged base pixels. Verified version 70, ZIP integrity, notices, native alignment and V3 signer matching 0.69. Device gallery rendering and responsiveness unverified. No publication or OTA.

## Phase 7 ongoing — Android 0.71 local test

Camera zoom buttons now follow the reported hardware limit up to 2× and highlight the selection. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 2,001 simulated zoom limits, invalid capability fallback, five boundaries and 4,000 crop ratios. Verified version 71, ZIP integrity, notices, native alignment and V3 signer matching 0.70. Parsed 17 camera flow steps via PyYAML. Maestro, device capture quality and UI behavior remain unverified. No publication or OTA.

## Phase 7 ongoing — Android 0.72 local test

Zoom changes clear framing scores, meter and speech while disarming Auto shot. Re-selecting the current zoom leaves the hold intact. PixelCopy requests taking over 350 ms reset the hold. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including the 350 ms boundary, clock reversal, renewed holds with and without pinned angle and 2,001 simulated zoom limits. Verified version 72, ZIP integrity, notices, native alignment and V3 signer matching 0.71. Device behavior unverified. No publication or OTA.

## Phase 7 ongoing — Android 0.73 local test

Window focus loss disarms Auto shot and clears framing cues. PixelCopy waits for window focus. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including stale callback tokens, explicit re-arm, fresh 600 ms hold and 350 ms frame delivery boundary. Verified version 73, ZIP integrity, notices, native alignment and V3 signer matching 0.72. Android focus callbacks and device capture remain unverified. No publication or OTA.

## Phase 7 ongoing — Android 0.74 local test

Auto shot shows a 95% match target and separate 600 ms hold progress. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 600 simulated hold time points, capture, frame gap, lost match and disarm. Verified version 74, ZIP integrity, notices, native alignment and V3 signer matching 0.73. UI timing and camera behavior require device testing. No publication or OTA.

## Phase 7 ongoing — Android 0.75 local test

Auto shot rejects frames when the coach lacks enough outlines to give a cue. The indicator distinguishes missing detail, angle drift and stale sensor readings. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 63/64 overlap without a cue, angle drift, stale sensor and renewed hold. Verified version 75, ZIP integrity, notices, native alignment and V3 signer matching 0.74. Device checks pending. No publication or OTA.

## Phase 7 ongoing — Android 0.76 local test

Voice guidance checks outline detail, sensor freshness and pinned alignment before speaking framing cues. Changed instructions stop previous speech. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 16 guidance priority cases and coach pacing tests. Verified version 76, ZIP integrity, notices, native alignment and V3 signer matching 0.75. No Android speech or sensor execution. No publication or OTA.

## Phase 7 ongoing — Android 0.77 local test

Offline coaching skips network voices and voices flagged as uninstalled. Startup timeout (10 seconds), rejected speech requests and service exceptions fall back to visual guidance. ARM64 debug build passed with 11 warnings. verify-android.sh exited 0 including 16 voice eligibility cases, 16 guidance priority cases and pacing tests. Verified code 77, ZIP integrity, notices, native alignment and V3 signer matching 0.76. Android speech service lifecycle untested. No release or OTA.

## Phase 7 ongoing — Android 0.78 local test

Migrated Zoom, JpegRotation and AnalysisPace to Kotlin. Kotlin 2.2.21 with 2.0 language and metadata compatibility resolved D8 8.6.2 metadata warnings. ARM64 debug build passed with 11 Java warnings. verify-android.sh exited 0 including 2,001 zoom limits, 4,000 crop ratios, 1,440 angle pairs and thermal timing. DEX check found all three Kotlin sources and no direct Kotlin runtime calls. Negative control rejected 0.77. Verified version 78, ZIP integrity, notices, native alignment and V3 signer matching 0.77. No publication or OTA.

### Android 0.79 test build and web migration

Following 0.78, EvRange and ReferenceMask now use Kotlin. The Android build completed with 11 warnings. The verification suite passed 58,208 exposure positions and 100 pending mask switches plus cancellation, duplicate and stale delivery. Five Kotlin helpers passed DEX inspection with no direct Kotlin runtime calls. ZIP, alignment and v3 signature checks passed with the 0.78 signer. APK SHA-256 is `ceb90c605423c8a2182b781e39b056e08339a1a13c9da323d446c113a3a91740`.
Windrose 3D now builds from typed-ui/source.ts. TypeScript 5.9.3 output check passed and the parsed JavaScript matched the original.

Phase 7 remains open. There are 38 Java sources under apps/mobile/android. Next, verify EV, overlay switching and cancellation, the 2× zoom cap, large photo import, AI Portrait, 4K and PNG readback on Redmi hardware. No device, Maestro or Xcode verification here. The zoom cap alone cannot guarantee quality. Signed OTA delivery remains unavailable. No release or content refresh.

### 0.80 migration checkpoint

Android test APK SHA-256 `350c9c0e7f978ec76a3fe8259051dfe878cb077ff6ce5c3a5e212e3a3a9b0db2`. CaptureWait and WhiteBalance migrated to Kotlin. The first build referenced an unpackaged Kotlin constructor marker. Moving the deadline calculation to the request instance removed it. The rebuilt verification script exited 0 with 11 compiler warnings, 512 white-balance combinations, 1,000 capture cycles, seven Kotlin DEX checks, 4K strip equivalence, portrait and export tests, ZIP, alignment, notices and v3 signature. The signing certificate matches 0.79.

The Rust DNG generator matched all 9,216 fixture bytes. The strict TypeScript WebGPU bridge compiled with identical parsed output. Next production build and type check passed. Two concurrent Playwright runs exceeded the 90-second depth wait, including one using local models. With competing tests stopped, MODELS=/tmp node --test studio.test.mjs passed 1/1 in 76.471 seconds using local depth.onnx and cutout.onnx, Chromium and SwiftShader. RAW, exposure, depth, cutout, text and PNG passed. Remote fetching and performance under load remain unresolved.

Phase 7 remains open. 36 Android Java files remain. No connected Redmi, Android emulator or Xcode was available. Test repeated photo import, AI Portrait, 4K, capture deadlines, white balance, guide switching, 2× cap and saved PNG readback on device before release. No GitHub or OTA publication.

### 0.81 Android migration checkpoint

The local arm64 test build moves AngleTarget, FrameWindow, PreviewMeter, FocusAssist, CodecProbe, PreviewPixels, Develop and DeviceHeat to Kotlin. There are now 15 Kotlin source files and 28 Java source files under apps/mobile/android. The compiler now sees the Android platform jar. Kotlin parameter assertion generation is disabled to avoid linking Kotlin runtime calls into this standalone DEX. Preserve non-null contracts at Java call sites.

The final build and verify-android.sh exited 0 with 11 compiler warnings. Results include 24 frame layouts, 256 gray levels, 404 focus positions, 361 headings, 3840×2160 strip equivalence, portrait and export checks. All 15 Kotlin modules passed DEX inspection. ZIP, alignment, notices, version and v3 signature passed. The signer matches 0.80. SHA-256 is `0dca004ea44d84afa56335c3de64147af33753e8c1e4ce754ca0f863c1a2ad6a`.

Phase 7 is open. Test the native Develop.render binding and Android thermal service on the Redmi, then repeat large photo import, 4K, AI portrait, filter preview, reference, 2× zoom and PNG save/readback. The host suite does not exercise physical camera hardware. No attached Android or iOS device, ADB, Xcode or connected device farm was available. Continue Kotlin migration with the remaining imaging and capture classes. No release or OTA refresh.

### 0.82 Android test checkpoint

Migrated ExposureSteps, LookSample and StripRenderer to Kotlin, including shutter durations and labels, scaled reference profiles and bounded-memory export. The standalone Android folder now has 18 Kotlin files and 25 Java files. This is a partial migration. The initial build generated a missing Kotlin Intrinsics call at Bitmap.createScaledBitmap. Explicit nullable handling removed that call.

The replacement build and verify-android.sh exited 0. Verification covered 48 shutter speeds, 65,536 JPEG matte combinations, strip equivalence through 3840×2160, portrait strips, staged export recovery, 18 Kotlin modules in DEX, ZIP integrity, 16 KB library alignment and v3 signing. Signer matches 0.81. Test APK SHA-256 is `ac45f80e890cdec6a52619ef53679c2d78e45d2c839cea003ff72d738a285dec`. The separate verify-sampling.sh host test passed for five image dimensions, white profile, transparency and a failed scale operation.

Next, migrate EditHistory.State and ReferenceLook alongside Filters. Four Kotlin visibility warnings in StripRenderer concern the Java package-private types that Kotlin 2.4 will reject. The Java compiler also emitted 11 warnings. Keep Kotlin 2.0 compatibility for the existing D8 until that work is verified. Phase 7 remains open. Physical Android and iOS tests including native camera controls, overlay, photo import, AI portrait, 4K, 2× limit and PNG readback remain pending. No OTA content or GitHub release was published.

### 0.83 Android test checkpoint

Filters, EditHistory and ReferenceLook now use Kotlin. The earlier StripRenderer visibility warnings are resolved. The standalone Android source folder has 21 Kotlin files and 22 Java files. There are also 27 Java test files and two Java files in the separate engine harness.

The build and verify-android.sh passed with 11 Java compiler warnings. The suite covered 169 filter gallery combinations, 65,536 identity samples, 50 undos, strip export, staged recovery, signature, alignment, notices and Kotlin DEX inspection. The separate sampling suite passed. The 0.82 Java and 0.83 Kotlin implementations produced identical profile and pixel digests on 65,536 seeded pixels processed across 13 options and six strengths. Test APK SHA-256 is `ef0a1700d208b105114eafef2d1008ecbded47292351035601f9ec86c90c96be`. The signing certificate matches 0.82.

Phase 7 remains open. Continue with portrait strips and overlay geometry. Verify reference import, filters, camera zoom, 4K, portrait processing and PNG readback on the Redmi. Physical Android and iOS testing remains unavailable. No GitHub publication or OTA refresh.

## 0.84 migration and test build

Moved auto shutter, framing guidance, overlay geometry, portrait strips and reference imports to Kotlin. Converted Next configuration and the browser regression test to TypeScript. The debug APK passed v3 signature verification with the prior test certificate, the DEX runtime check and verify-android.sh (exit 0). APK SHA-256 is `82e108eeca1e980d1bfa43fc97a40e6c8af51b3ff8ff9fc5119bfe7b552e54ee`.

Studio strict tsc and Next webpack production build passed. Playwright with local ONNX files passed 1/1 in 50.41 seconds covering RAW, WebGPU exposure, depth, cutout, text and PNG.

Migration remains open. Continue with the 17 Android Java app files and remaining Java harnesses. On physical Redmi hardware check 4K, portrait, gallery import, camera through 2×, compare and saved PNG. No physical device was available. No phase advancement or OTA release.

## Android 0.85 migration

Converted AngleView, MeterView, SmartOutline and seven host test classes to Kotlin. The APK still excludes the Kotlin runtime. The DEX check passed for all 29 Kotlin modules. Host Kotlin tests use the compiler's standard library.

The debug APK passed verify-android.sh (exit 0, 67 pass messages) including 2,001 zoom limits, 4,000 crop ratios, 361 headings, 512 white balance combinations, 4K strip equivalence, portrait and export recovery. APK signature v3 passed. SHA-256 is `3f8a546ab718d0faf293d1bcadb129eb3f55dd7aa5e6a99eaa84fd532f8b311f`.

14 app Java files and 22 Java test or harness files remain. Hardware checks are blocked without a connected device. Verify 4K, portrait, gallery import, 2× camera, overlays and saved PNG on Redmi hardware before claiming crash resolution. No OTA changes.

## 0.86 Android test build

Migrated Pinterest URL handling, metadata selection, bounded downloads and redirect checks to Kotlin. A stalled stream now reports an import error instead of looping. The first build called an unpackaged Kotlin helper. Replaced scheme normalization with a case-insensitive HTTPS check and rebuilt.

verify-android.sh exited 0 with 68 pass messages including the new stalled-read, uppercase HTTPS, metadata and five invalid redirect cases. The APK passed v3 signature, alignment, manifest, DEX and native library checks. SHA-256 is `f7a728ca16528d0a8d32c76be732c4105aa5c9deab220906d184e2a404c4dd16`.

30 Kotlin and 13 Java application files remain in the mobile Android directory. The 20 Java host tests and two engine harness files also need conversion. Physical hardware and live Pinterest downloads remain unverified. On a Redmi test public Pin sharing, cancellation, repeated photo import, portrait, 4K, 2× camera, and gallery PNG output. No OTA update or phase advancement.

## Android 0.87 migration

Converted 10 Android Java files and 11 JVM test files to Kotlin. The converted code covers native job dispatch, service failures, exit summaries, portrait inference, overlay gestures, capture recovery and export verification. The APK includes the Kotlin 2.2.21 standard library and its notice. The build uses checksum-pinned D8 8.11.18 to handle Kotlin metadata.

The debug test APK passed verify-android.sh with exit 0 and 68 pass messages, including interrupted writes, byte comparison, 4K strip rendering and portrait processing. The DEX checks confirmed Kotlin class references, and the existing local test certificate verified with v3. SHA-256 is 696de260cb969444f74745cc3da48c5f35e867d77803107e9c85538473e6bca4.

Remaining Java includes Capture, Guide and Lab in the app, nine mobile host tests and two standalone engine harness files. Physical-device checks remain blocked. Verify service failure recovery, 4K, portrait, file picker, camera and zoom, Pin overlays, export and reopen on Redmi hardware. No OTA or phase change.

### Android host tests after 0.87

Converted AutoShutter, PortraitStrip, PreviewPixels, ReferenceImports, SmartOutline and StripRenderer tests to Kotlin. The full verify-android.sh run exited 0 with 68 pass messages. No APK code changed in this batch. CaptureQueueTest, OverlayTest and ExportQueueTest remain Java. Physical Android verification is outstanding.
