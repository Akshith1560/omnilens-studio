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

Android 0.11 local test build /workspace/OmniLens-Studio-0.11.apk (code 11, SHA-256 0000d2bc3f8996b583e9f52658efff8af1fd3a9922ab7b511fcfa7ff30d965a1). On Redmi load an asymmetric reference, enable voice, mirror it and verify the prompt reverses while the live scene stays unchanged. Drag Split compare to both edges, return to Outline and check opacity restoration. Check AI person mode and original JPEG orientation. The full target still drives scoring during split. Repeat 0.10 device checks. No adb, Maestro or Xcode in this environment. Keep Phase 7 open.

Android 0.12 local test APK /workspace/OmniLens-Studio-0.12.apk (code 12, SHA-256 302e9968d13cc8367d0f20e9ffc0d712f1bd40cfa1876a6dc919739ed445b8f5). On Redmi test Gallery and Pinterest with asymmetric references. Check Outline at both zoom limits, mirror alignment, fallback on blank photos and rapid style switches while processing. Faint lines can end at abrupt contrast changes after thinning. JVM fixtures document both abrupt and gradual cases. Verify prior crash reports and live camera behavior on device. adb, Maestro and Xcode unavailable here. Keep Phase 7 open.

Android 0.13 local test APK /workspace/OmniLens-Studio-0.13.apk (code 13, SHA-256 0abe577391e6e7bf041b822725e7c29648144cee28a3b4d8b580237fc377270c). On Redmi pinch an asymmetric reference, lift one finger and pan. Verify lock, reset, mirror and split divider. Check auto shot cancels on movement and coaching tracks the new position. Repeat in AI person and Outline modes. Confirm camera zoom and saved JPEG are independent. Rotation and aspect presets remain open. No adb, Maestro or Xcode available. Keep Phase 7 open pending device checks.

Android 0.14 local test APK /workspace/OmniLens-Studio-0.14.apk (code 14, SHA-256 2b4951eecc378409fd989983b61eefdd0faf872ffb0fc4d340a206116f5904ac). On Redmi twist an asymmetric guide, combine with pinch and pan, release near 90°, then check mirror, lock, reset, auto-shot cancellation and coaching alignment. Rotation crops the reference to avoid empty corners. Test all overlay styles and original JPEG preservation. Aspect ratio presets remain open. No adb, Maestro or Xcode here. Keep Phase 7 open pending device checks.

Android 0.15 test APK /workspace/OmniLens-Studio-0.15.apk (code 15, SHA-256 611b342623944c448f3700841cb9a79ed0f28c39efa779e4469d721e15c65547). On Redmi run apps/mobile/tests/overlay.yaml and camera.yaml. Check Camera → Overlay → Ratio before and after import, grid toggle, all five shapes, mirrored and rotated guides, Full preview and unchanged JPEG dimensions. Confirm edges outside the guide do not affect matching and changing ratio disarms auto shot. adb, Maestro and Xcode unavailable here. Keep Phase 7 open.

Android 0.16 local test APK /workspace/OmniLens-Studio-0.16.apk (code 16, SHA-256 a4a271c830699362c0ccae3004218b31fe51388f9eba478e74c347b961541b4d). On Redmi enable Camera → Pro → Show preview RGB meter with and without a reference. Check bright and dark scenes, change aspect ratio, background and resume, then hide meter. Verify JPEG stays clean. Preview sampling is approximate and lacks RAW calibration. Repeat 0.15 checks and prior crash scenarios. No adb, Maestro or Xcode here. Phase 7 remains open.

Android 0.17 local test APK /workspace/OmniLens-Studio-0.17.apk (code 17, SHA-256 53007dd5c70c506cfe99a2cdc79347a501940cff35b9d8f588b0bfa1490958dd). On Redmi compare close text and a distant scene at both slider limits. Check JPEG sharpness, autofocus restoration and macro transitions. Test peaking colors with and without the RGB meter, frame guides, reference, and after backgrounding. Peaking uses coarse preview contrast only. Repeat earlier crash tests. No adb, Maestro or Xcode available. Phase 7 stays open.

Android 0.18 local test APK /workspace/OmniLens-Studio-0.18.apk (code 18, SHA-256 1c8c99e186d86fce2ef6f6aadf6136d831ab8982933e6f98a0c757828e4b323f). On Redmi test Camera → Pro → ISO and shutter speed. Compare JPEG EXIF against short and long requests. Preview and meter cap exposure at 1/15 s. Verify cancellation, Auto exposure, focus, macro transitions and backgrounding during long capture. Repeat earlier crash checks. No adb, Maestro or Xcode here. Phase 7 remains open. Check disk space before rebuilding.

Android 0.19 local test APK /workspace/OmniLens-Studio-0.19.apk (code 19, SHA-256 9c5b021363da57517b6545913e3babfd3bbd2b6dbde48c85530b694f340686b2). On Redmi check Camera → Pro → White balance under daylight and indoor light. Compare preview and JPEG, test auto lock after settling and return to Automatic. Repeat with manual exposure. Kelvin and tint pending. Repeat earlier device crash checks. No adb, Maestro or Xcode here. Keep Phase 7 open and check free space before rebuilding.

Android 0.20 test APK /workspace/OmniLens-Studio-0.20.apk (code 20, SHA-256 4e837e8c93ef29e16675cf07dd7f097b7d650acb940c1af2a798bf0605254fa8). On Redmi verify exposure steps, both limits, 0 EV reset, Pro → Automatic, manual exposure disabling and reopening. Compare brightness and JPEG EXIF. Repeat previous crash checks. No adb, Maestro or Xcode here. Phase 7 stays open. Used TMPDIR=/dev/shm for staging due to limited workspace space.

Android 0.21 local test APK /workspace/OmniLens-Studio-0.21.apk (code 21, SHA-256 00de9658016a5658fb872d3c6a0ff4758a10996d8a9d462a56ba414148b8fa7b). Run camera.yaml, studio.yaml and overlay.yaml on Redmi. Repeat prior 4K, AI portrait and import crash scenarios. Capture using a warm reference and check Match colors, replacement, off, undo, redo and reset. Verify PNG and WebP transparency, white JPEG backing, cancellation, reopened dimensions and original JPEG integrity. Export remains limited to a 1600 px preview. Check iOS divider drag, mirror and five ratios under Xcode. TypeScript and five Jest tests passed. No adb, Maestro or Xcode available. Use TMPDIR=/dev/shm for builds, about 104 MiB remained on disk after packaging. Keep Phase 7 open. RAW burst, spatial tracking, broader mobile integration, full-resolution edits and device gates are outstanding. No public update.

Android 0.22 local test APK /workspace/OmniLens-Studio-0.22.apk (code 22, SHA-256 b9a2ed8cbaea16f2e1b028cd6cfb56ea086b9e73308656e5d81e5be984e8feb1). On Redmi try 12 MP Gallery and Camera sources, detail, filter and Match colors, then Export → PNG • source size. Reopen to check dimensions, orientation, alpha, strip seams and original preservation. Test low heap, cancelled picker, inaccessible source and portrait fallback. Full bitmap decode still required. Larger than 16 MP, portrait effects and JPEG/WebP remain preview-only. No adb, Maestro or Xcode here. Keep Phase 7 open. Continue using TMPDIR=/dev/shm to stage builds and check free disk space.

Android 0.23 local test APK /workspace/OmniLens-Studio-0.23.apk (code 23, SHA-256 8e9ff180db54ffd8fe838c5069684a0b85b8d9122b966ba1d3e7e68c3bf4422f). Repeat the 0.22 tests on Redmi for JPEG and WebP, including 12 MP photos and transparent PNG inputs. Verify reopened dimensions, white JPEG backing, WebP alpha, low-memory fallback and portrait restrictions. WebP reserves additional encoder headroom. No adb, Maestro or Xcode available. Keep Phase 7 open. Only about 51 MiB workspace disk free. Continue staging in /dev/shm and check capacity before another build.

Android 0.24 local test APK /workspace/OmniLens-Studio-0.24.apk (code 24, SHA-256 f996b7a9d4def5af703296b2bcef75d0d63c2e65ab614d5eb703230ec2fe8a0c). Test 12 MP portraits on Redmi. Reopen source-size cutout PNG and WebP for alpha, JPEG for white backing, and blur and color pop for seams and alignment after rotation. Check peak memory and previous crash scenarios. Reuses 256 square preview mask. JVM tests do not exercise Android codecs. No adb, Maestro or Xcode. Keep Phase 7 open. About 25 MiB disk left. Use TMPDIR=/dev/shm and verify capacity before saving another APK. Preserve prior builds.

Android 0.25 test APK /workspace/OmniLens-Studio-0.25.apk (code 25, SHA-256 fa8622e2bfb13e33872f5c8414098cb203ffde8ec14dfb242400ec038929a322). Verified APK moved from target to avoid duplication. About 24 MiB free, less than another debug APK. Preserve versioned builds. Stage in /dev/shm and ensure space before signing. On Redmi measure actual reference update rate with meter and peaking. Check pause, cooldown, explicit rearming, resume and prior crash cases. Test severe status via emulator or mocked provider without heating hardware. No adb, Maestro or Xcode here. Phase 7 remains open.

Android 0.26 local test APK /workspace/OmniLens-Studio-0.26.apk (code 26, SHA-256 5c92af5dd7f56d929cbfe8726c4e625dbdf46e9c8ddcb11a2793c7b13a852340). Run diagnostics.yaml on Redmi. Under Diagnostics check Recent app exits before and after 4K, portrait and gallery import. Match timestamps to test actions. Exit history can include earlier versions. The symbolized library remains in Cargo target. Inactive ignored webpack cache moved to temporary RAM storage, so the next web build may regenerate it. Continue TMPDIR=/dev/shm staging. adb, Maestro and Xcode unavailable. Phase 7 open.

Android 0.27 test APK /workspace/OmniLens-Studio-0.27.apk (code 27, SHA-256 4ff27d95a576788fa262bebe54028c2265014de8559c9de3e5906609066c766d). On Redmi pin a camera angle in Pro. Verify marker direction while turning left, right, up and down. Check roll tick, 2° alignment, background and resume, sensor drift, clear and use with overlays. Auto shot remains independent. This fallback cannot track physical camera position. Repeat earlier device tests. No adb, Maestro or Xcode here. Use TMPDIR=/dev/shm. Phase 7 open.

Android 0.28 test APK /workspace/OmniLens-Studio-0.28.apk (code 28, SHA-256 68c16004ff6b940efb194c412cbe922e24afec03c16bb22dbf82788a8fae5050). Supersedes 0.27 independent Auto shot behavior when pinned. On Redmi check that turning away or rolling during a 95% match prevents capture, realigning starts a fresh 600 ms hold and exactly one JPEG is saved. Check focus sound and haptic, pause and resume cancellation, manual capture and unpinned fallback. Sensor samples older than 350 ms block pinned auto capture. Repeat earlier crash tests. No adb, Maestro or Xcode here. Keep Phase 7 open. Use TMPDIR=/dev/shm.

Android 0.29 test APK /workspace/OmniLens-Studio-0.29.apk (code 29, SHA-256 8c3a4b6ddb4072353b0c3d37d989c373f091a662e75fe916a8fb9cc9dfbfe2d5). On Redmi test pause and resume during exposure, JPEG delivery and storage. Check a queued photo saves once, an interrupted exposure reports retry, and no automatic retake occurs. Verify recovery after save failure and long exposures. A JPEG not yet delivered at shutdown or not yet staged at process death can still be lost. JVM tests cover state and storage separately, not Camera2 timing. No adb, Maestro or Xcode here. Keep Phase 7 open. Use TMPDIR=/dev/shm.

Android 0.30 test APK /workspace/OmniLens-Studio-0.30.apk (code 30, SHA-256 1372e514ea8eb0fcbdd27cd369879ded46662674757a0c4cd67494fb9ba632c5). On Redmi test Camera → Pro → Recover pending JPEG with two staged photos. Cancel, retry the second, check Gallery contains exactly one copy and verify the first remains selectable. Test an unavailable destination and repeat 0.29 lifecycle checks. JVM checks do not cover Android provider behavior. No adb, Maestro or Xcode here. Keep Phase 7 open. Use TMPDIR=/dev/shm.

Android 0.31 test APK /workspace/OmniLens-Studio-0.31.apk (code 31, SHA-256 7d91f07966ac4c2de430015d2d49eb01815bbd2c1e9c30b04bd7827d73e85d64). On Redmi verify pending MediaStore rows support sync and readback before publication. Measure large JPEG save latency and test interruption, retry and exactly one visible photo. On Android 9 check matching and conflicting existing files. JVM fixtures cover file and stream logic only. Repeat earlier crash scenarios. No adb, Maestro or Xcode here. Keep Phase 7 open and stage in /dev/shm.

Android 0.32 test APK /workspace/OmniLens-Studio-0.32.apk (code 32, SHA-256 76a892bf91c367e75c53eb396ebd656ef36743b5dc8285944439a53c804a4924). On Redmi export PNG, JPEG and WebP at preview and source sizes to local storage. Verify status and reopen files. Test delayed or unavailable provider readback and large-file latency. A matching digest only confirms bytes returned by the provider. Failed exports have no durable retry queue. Repeat earlier device tests. No adb, Maestro or Xcode here. Keep Phase 7 open. Use TMPDIR=/dev/shm.

Android 0.33 test APK /workspace/OmniLens-Studio-0.33.apk (code 33, SHA-256 bf292be044ff6a93d2e61169ecf7c85afa1c152b3c0205c268c93046a4d60b50). Test Export → Pending exports on Redmi after failed or unreadable saves. Check Files before retrying. Verify cancel, save again, removal after verification and discard without deleting external output. Exercise low space, process death during delivery, large files and earlier crash scenarios. Only fully staged exports survive. JVM tests use synthetic bytes. No adb, Maestro or Xcode here. Phase 7 stays open. Stage builds in /dev/shm.

Android 0.34 test APK /workspace/OmniLens-Studio-0.34.apk (code 34, SHA-256 bdf7ef1c391f9ec5e6b3e7b7951acb7ee18d8724d7f98bc54abe93ad7c5f8f1f). On Redmi select the second pending export, tap Save again, recreate the Activity while the picker is open and verify only the selected file is delivered. Repeat with cancel and each format. Requires Android saved state and an intact staged file. Fresh exports and editable sessions are outside this fix. JVM filename checks passed, picker lifecycle and earlier crash cases unverified. No adb, Maestro or Xcode available. Phase 7 remains open.

Android 0.35 test APK /workspace/OmniLens-Studio-0.35.apk (code 35, SHA-256 73c013f93e5e6d17af4d0ebce57484917c020cd4991c3f8ebcef328a5337e018). On Redmi open landscape, portrait and transparent photos, apply a filter and drag across the edited preview. Check alignment, release and cancellation, Show original, undo and edited-only export. Repeat large photo import, 4K and AI portrait crash checks and 0.34 picker test. JVM checks cover divider clamping only for the gesture. No adb, Maestro or Xcode available. Phase 7 remains open.

Android 0.36 test APK /workspace/OmniLens-Studio-0.36.apk (code 36, SHA-256 9b68898626eba673575849ecbbac0c127f442774989b4610b29caa5b33784ee6). On Redmi test AI portrait with a person and an empty scene. Run Diagnostics → Run 4K test, verify editing remains available after worker interruption and check Recent app exits after any quit. Repeat photo import, comparison and export tests. JVM tests cover message mapping and timing validity only for this change. No adb, Maestro or Xcode here. Phase 7 stays open.

Android 0.37 test APK /workspace/OmniLens-Studio-0.37.apk (code 37, SHA-256 65345538a9d27f78fe60066b23d4ac6f70b7d6ab3b486ab1e5d67fceb39b26b1). On Redmi close the editor during slow photo import, repeatedly open large photos, and check preview dimensions and source-size export options. Low-memory retries cap the long edge at 800 for photos or 160 for color references. JVM tests inject exceptions and cannot cover OS process kills. Repeat earlier 4K, portrait and export tests. No adb, Maestro or Xcode available. Phase 7 remains open and signed OTA updater is absent.

Android 0.38 test APK /workspace/OmniLens-Studio-0.38.apk (code 38, SHA-256 3eb0a6d52d65696e633c6eb1fe7b090dad2583598b829ea0414d67be99559f63). On Redmi open Filters, try each gradient at 0, 50 and 100 percent, cancel and verify unchanged history. The 320 px thumbnail isolates the filter on the original. Apply combines it with existing edits. Check undo and source-size export, then repeat photo import, 4K and AI portrait crash tests. No adb, Maestro or Xcode here. Phase 7 open. Signed updater absent.

Android 0.39 test APK /workspace/OmniLens-Studio-0.39.apk (code 39, SHA-256 7458dfd7ee56f1f01d5c14060ace7b74100c7994dd3d8fd65b03e170911d9e2f). On Redmi load Gallery or Pinterest in Camera → Overlay → Split compare. Test each side, drag to both extremes, mirror, cancel and return to Photo overlay. Check the coach still uses the full target and saved JPEG excludes the overlay. Repeat import, portrait, 4K and export checks. JVM tests cover geometry, not Android rendering. No adb, Maestro or Xcode here. Phase 7 open. Signed OTA updater absent.

Android 0.40 test APK /workspace/OmniLens-Studio-0.40.apk (code 40, SHA-256 fb30e68664192e8411fec9f2994e3b4f615d5713f5b921a95d74a154078d6aab). Test Camera → Overlay → AI silhouette with Gallery and Pinterest references on Redmi. Check partial figures, empty scenes, rapid style changes and leaving camera during inference. Repeat photo import, portrait, 4K and export checks. JVM tests used synthetic masks. Real segmentation and camera behavior unverified. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. Disk space low (~44 MB), use /dev/shm for staging.

Android 0.41 test APK /workspace/OmniLens-Studio-0.41.apk (code 41, SHA-256 d571a0f3900144425361a64be4d2739a7421e3c69dac899b0263ea660a179897). On Redmi test Camera → Overlay → Outline color with both Outline and AI silhouette. Check bright and dark backgrounds, opacity, rapid switching during inference, and untinted photo and split modes. Repeat 4K, portrait, import and export checks. JVM tests used synthetic pixels. No adb, Maestro or Xcode. Phase 7 open. Signed updater absent. About 29 MB free, stage in /dev/shm.

Android 0.42 test APK /workspace/OmniLens-Studio-0.42.apk (code 42, SHA-256 cbc183b228678a35d3e4ba9b9f4f5d9af6b5c21ca99af2d24302cff7b378611f). On Redmi wait for AI silhouette, change colors and switch to AI person only. Confirm the detection prompt stays gone until a new photo is loaded. Replace or clear during detection and check for stale overlays. Repeat import, 4K, portrait and export checks. JVM cache tests use objects, not real masks. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. Only 14 MB free. Reclaim generated cache space before the next APK and stage in /dev/shm.

Android 0.43 test APK /workspace/OmniLens-Studio-0.43.apk (code 43, SHA-256 bb69906328d71b7beb2d9855cfa9dc670b483c211c5426df30c809ada510ca79). On Redmi switch between AI person only and AI silhouette and change color during detection. Verify one detection prompt and latest selection, then test cancellation by switching to Photo overlay or replacing the reference. Repeat import, 4K, portrait and export checks. JVM tests cover state only. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. Moved generated host ash cache to temporary storage, about 166 MB free after rebuild.

Android 0.44 test APK /workspace/OmniLens-Studio-0.44.apk (code 44, SHA-256 e0c75771b5ab92c03d27b2902428f2f24acd24abb8c6221c58e6c88cac41ec3a). On Redmi keep an existing guide, load a slow Pin and reopen Overlay → Cancel import. Check replacement, clearing, leaving camera and completion with menu open. Cancellation suppresses stale results but blocking reads or decodes can delay subsequent imports. JVM checks used in-memory streams. Repeat photo import, portrait, 4K and export checks. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. About 151 MB free.

Android 0.45 test APK /workspace/OmniLens-Studio-0.45.apk (code 45, SHA-256 d2c9ef00b68794a7468e40b8c86c2a287072e31842bfbde866d6673d048d29dd). On Redmi replace a slow Pinterest import with Gallery, change an existing guide during download and test repeated cancellation and camera exit. Check memory while two decodes overlap. If both workers block, newest selection waits. JVM tests simulated blocking. Repeat import, portrait, 4K and export tests. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. About 137 MB free.

Android 0.46 test APK /workspace/OmniLens-Studio-0.46.apk (code 46, SHA-256 6506f8994ffbc6ff3f568561b013173e4306a1fc2a45778ae2daace6fe1ca280). On Redmi replace large Gallery and Pinterest references rapidly, cancel mid-decode, leave camera and verify latest overlay and JPEG dimensions. Check memory and reduced guide clarity on overlap. JVM tests used simulated decoder errors. Repeat portrait, 4K, photo import and export checks. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. About 122 MB free.

Android 0.47 test APK /workspace/OmniLens-Studio-0.47.apk (code 47, SHA-256 213edce7479f0b033afe8cdfd8ccbdf134434b92bbf78aff291f46c507e57cd6). On Redmi paste a public Pinterest share message with caption and one link into Camera → Overlay → Paste Pinterest link. Check short links, direct images, multiple-link rejection, Gallery fallback and AI silhouette. Tests used sample text and metadata. Repeat prior import, portrait, 4K and export checks. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. About 107 MB free.

## Resume on integration/android-0.48

Merge 338331a combines the previously divergent histories described in GitHub issue 6. Continue on the integration branch. Local main remains 0.47. Android 0.48 code 48 ARM64 debug APK /workspace/OmniLens-Studio-0.48.apk SHA-256 47fbd4109535b1803f28a36e6a03384a174cf6cf39d6c1e8bd58d382b6417dc1. Build and regression checks passed. See PROGRESS.md for browser checks. License texts are present. Review rawloader LGPL source and relinking obligations before redistribution. No public release or push.

Phase 7 remains open. Run a fresh web production build with sufficient disk space. On Redmi Note 14 5G verify upgrade from 0.47, photo import, portrait and 4K exits, export recovery, live public Pinterest links, overlays, 2× cap and macro. Capture sanitized crash diagnostics. Run Maestro and Xcode checks on equipped hosts. No adb, Maestro or Xcode here. Signed updater absent. Preserve GitHub workflow pins, web assets and both Android packaging scripts. Use /dev/shm for temporary staging.

## 0.48 follow-up on integration/android-0.48

Fresh production web build and Playwright gate now passed. APK unchanged, SHA-256 47fbd4109535b1803f28a36e6a03384a174cf6cf39d6c1e8bd58d382b6417dc1. Next run maestro test apps/mobile/tests/native-jobs.yaml on a cool Redmi and inspect omnilens-4k-result. The test checks worker completion, not timing compliance. Run the four other flows and manual checks above. No adb, Maestro or Xcode in this workspace. Real camera, photo import, 4K and portrait exits still unverified. Phase 7 open. Signed updater absent. Keep license review before redistribution. About 90 MB free after moving webpack cache.

## Android 0.49 local test

/workspace/OmniLens-Studio-0.49.apk (code 49, SHA-256 7cf668c6eb2820f5754b82037ebda45fba7d73000f3d111271a81234445a792b). Continue on integration/android-0.48. On Redmi run native-jobs.yaml and repeat photo open, portrait, 4K and export checks. After unexpected exits inspect Diagnostics → Recent app exits for task, process, timestamp and reason. Labels can be missing or stale and cannot prove cause. JVM tests cover token handling only. No adb, Maestro or Xcode. Phase 7 open. Signed updater absent. License review still required before redistribution. About 75 MB free.

## Android 0.50 local test

/workspace/OmniLens-Studio-0.50.apk (code 50, SHA-256 230b7b7de119ea3359cbca8d2a7d6c0ddc5d9184f92148cd427e8a963d6080cc). Continue on integration/android-0.48. On Redmi upgrade from 0.49, run native-jobs.yaml and repeat photo open, portrait, 4K and export checks. Compare installed and task builds in Diagnostics → Recent app exits. Legacy records may lack build tags. Last PSS is sampled, not peak usage. JVM tests cover formatting only. No adb, Maestro or Xcode. Phase 7 open. Signed updater absent. License review pending before redistribution. About 60 MB free.

## Android 0.51 local test

/workspace/OmniLens-Studio-0.51.apk (code 51, SHA-256 4bdf66abef583fd73b928d5141934fd11623df3754c7defe05cdb4224ce43dd3). Continue on integration/android-0.48. On Redmi combine a filter and detail with all portrait modes. Compare preview and export edges, alpha, blur, undo and repeated mode changes. Measure memory and latency. JVM tests use arrays and do not cover Android bitmap rounding or real inference. Repeat native-jobs.yaml and prior import and export checks. No adb, Maestro or Xcode. Phase 7 open. Signed updater absent. License review pending before redistribution. About 46 MB free.

## Android 0.52 local test

/workspace/OmniLens-Studio-0.52.apk (code 52, SHA-256 45abe9143c032ca35a771a67d689186ee316493c3667a88b2af79c704e79b013). Continue on integration/android-0.48. On Redmi check repeated Detail and color edits with source-size export. Inspect strip seams and bottom edges and profile allocation and latency. JVM array tests cannot confirm Android memory behavior. Repeat portrait, photo open, 4K and native-jobs.yaml checks. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. Review licensing before redistribution. About 31 MB free, stage in /dev/shm.

## Android 0.53 local test

/workspace/OmniLens-Studio-0.53.apk (code 53, SHA-256 522d636fd564aadcd95294c7556b2504132bf23bf164bf5e96ec1e8363322ef2). Continue on integration/android-0.48. On Redmi export PNG and WebP lossless from identical edits at preview and source sizes. Compare decoded dimensions, visible pixels and alpha. Verify interrupted retries and 0.52 queue compatibility. Repeat prior crash checks. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. License review pending before redistribution. Only 17 MB free. Reclaim generated cache space before rebuilding.

## Android 0.54 local test

/workspace/OmniLens-Studio-0.54.apk (code 54, SHA-256 045865f16b7409b062839d0174e2716a967973406369c702ddf88d361100c86e). Continue on integration/android-0.48. On Android 11+ run Diagnostics → Test lossless exports or apps/mobile/tests/lossless.yaml. Expect 33,024 pixels per format. JVM checks tested comparison logic only. Still check actual saved files, source dimensions, recovery and prior crashes. No adb, Maestro or Xcode. Phase 7 open, signed updater absent. License review pending before redistribution. About 46 MB free after moving generated WASM cache to temporary storage.

## Android 0.55 local test

/workspace/OmniLens-Studio-0.55.apk (code 55, SHA-256 e182ea876497bdf36062ee2eebf4d5f9a98a8ef719e90968d7f49a15a1b829ec). Continue on integration/android-0.48. On Redmi use Export → Pending exports → select copy → Check saved file. Verify picker cancellation, rotation, mismatch, exact match and delayed cloud reads. Confirm only an exact match clears the selected private copy during checking. Repeat lossless and native job flows and prior crash checks. No adb, Maestro or Xcode. Phase 7 open. Signed updater absent, redistribution license review pending. About 32 MB free.

## Android 0.56 local test

/workspace/OmniLens-Studio-0.56.apk (code 56, SHA-256 27aa2517f99ef214fd2d698460b2c172764daf914dbc4569bbbfccf3e061d805). Continue on integration/android-0.48. On Redmi select similar pending exports, verify thumbnails and dimensions, test Keep and confirmed discard using disposable copies and verify external saves remain intact. Check unreadable preview fallback, retry, saved file comparison and earlier crash cases. JVM tests cover sampling math only for thumbnails. No adb, Maestro or Xcode. Phase 7 open. Signed updater absent, license review pending before redistribution. About 17 MB free, reclaim generated cache space before rebuilding.

## Android 0.57 local test

/workspace/OmniLens-Studio-0.57.apk (code 57, SHA-256 ff6bcf9592e27f3977cb765dfcd31d65d5c0fff75ca19160e1e9c00be1fce638). Continue on integration/android-0.48. On Redmi test process recreation while the save picker is open, fresh cancel, retry cancel, full storage and verified delivery across preview and source sizes. Check Pending exports after interruption. Completed files can be recovered, not editable sessions. Repeat previous crash and codec flows. No adb, Maestro or Xcode. Phase 7 open, signed updater absent, license review pending before redistribution. About 54 MB free after moving generated host core-engine cache to temporary storage.

## Android 0.58 local test

/workspace/OmniLens-Studio-0.58.apk (code 58, SHA-256 5f8799df7ce357c5e8742b97228be9059deeef5f9bf273fe7aa5b8701b655e7b). Continue on integration/android-0.48. The 0.57 export queue now has simulated partial-write tests and clearer recovery guidance. On Redmi verify Pending exports total and retry to another folder after a failed save. Local available space may differ from provider capacity. Check the first destination for a partial file. Repeat 4K Test, AI Portrait, Open Photo, PNG readback and picker recreation. No adb, Maestro or Xcode here. Phase 7 remains open. Signed updater absent, redistribution license review pending. Only 39 MB free before archiving.

## Android 0.59 local test

/workspace/OmniLens-Studio-0.59.apk (code 59, SHA-256 0f037a82808a6ece1aedb43bc57eb55ac694f9371522a30490509aa98ccd7e6f). Continue on integration/android-0.48. After 0.58 export recovery work, test repeated large photo opens and reference changes on Redmi. Check normal 1600 → 800 and constrained 800 → 400 preview limits on allocation retry. Reference limits remain 320 → 160. Compare source-size PNG dimensions with the original where available. Repeat AI Portrait and 4K Test and collect exit diagnostics for any crash. JVM tests simulate memory pressure only. Phase 7 open, adb, Maestro and Xcode unavailable. Signed updater absent, redistribution license review pending. About 25 MB free before archive, reclaim build cache space before next build.

## Android 0.60 local test

/workspace/OmniLens-Studio-0.60.apk (code 60, SHA-256 5e5c6cba10595be924231126d67642d7414bdc0526b3e84fb9e9dee9a65e73a4). Continue on integration/android-0.48. After 0.59 preview memory changes, 0.60 adds portrait model checks. Packaged tensor metadata and JVM failure tests passed. On Redmi repeat AI Portrait on a clear selfie and a landscape, check live reference masking, then Open Photo, 4K Test and PNG readback. Collect exit diagnostics if the editor or worker stops. No adb, Maestro or Xcode here. Phase 7 remains open. Signed updater absent and redistribution license review pending. Only 9 MB free before archiving, reclaim generated cache space before rebuilding.

## Android 0.61 local test

/workspace/OmniLens-Studio-0.61.apk (code 61, SHA-256 5a20dea5792ba1a79eda7737d175aa4e29391988d4c525195b27081c61e74e36). Continue on integration/android-0.48. After 0.60 portrait validation, the 4K worker now checks memory before JNI. The 411 MiB estimate excludes driver overhead. On Redmi compare a normal 4K run with a low-memory skip, check Recent app exits and confirm editing still works. Retest AI Portrait, Open Photo and PNG readback. Phase 7 open. No adb, Maestro or Xcode. Signed updater absent and redistribution review pending. Moved generated Rust cache and two stale Android staging directories to /dev/shm/omni61-cache.srwpXe. About 100 MB free.

## Android 0.62 local test

/workspace/OmniLens-Studio-0.62.apk (code 62, SHA-256 042b618221f0308d1d96d4c6b2f0a72b170d63ce3d487fdcec3df20c4e77c0b4). Continue on integration/android-0.48. The 0.61 memory guard remains. Run 4K on Redmi, reopen Studio diagnostics after relaunch and compare the last result with the status line. Check readability at large font sizes. If the editor exits before the callback, the saved result may be older. Consult Recent app exits. Repeat AI Portrait, Open Photo and PNG readback. Phase 7 remains open. No adb, Maestro or Xcode here. Signed updater absent, redistribution license review pending. About 86 MB free.

## Android 0.63 local test

/workspace/OmniLens-Studio-0.63.apk (code 63, SHA-256 d3c60b86e6b8876dd4ab2728f3a7d7d69eb43e50e597c00395b32fc0c96e9d3f). Continue on integration/android-0.48. On Redmi upgrade from 0.62 and check the old result says time unknown. After a completed run, interrupt a second benchmark and relaunch. Studio diagnostics → Last 4K attempt should show the new timestamp and no result if no callback arrived. Compare Recent app exits. Retry and check the result after relaunch at large font sizes. Repeat AI Portrait, Open Photo and PNG readback. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent, redistribution review pending. About 71 MB free.

## Android 0.64 local test

/workspace/OmniLens-Studio-0.64.apk (code 64, SHA-256 39f556516c2405b7fcf28b55b6923161bf0baef93f0f8f1150c7933a9775c218). Continue on integration/android-0.48. After 0.63 attempt tracking, check Studio diagnostics → Recent app exits on Redmi. Verify Share text opens the chooser, cancel and confirm editing resumes. Compare the preview with a local draft. Repeat 4K, AI Portrait, Open Photo and PNG readback. Match timestamps and build numbers before attributing failures. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending. About 56 MB free.

## Android 0.65 local test

/workspace/OmniLens-Studio-0.65.apk (code 65, SHA-256 a72e9eda092f5288739edab64934acf439da4d41b9ec927844200f5d1ef2a4c4). Continue on integration/android-0.48. On Redmi try Show original before editing and after applying Glacier at 0%. Check unchanged guidance, then apply 80%, drag across the preview, toggle original and export PNG while viewing the original. Verify saved edits, undo, redo and TalkBack labels. Repeat 4K, AI Portrait and Open Photo. Use 0.64 diagnostic sharing if needed. Phase 7 open. No adb, Maestro or Xcode. Signed updater absent and redistribution review pending. About 42 MB free.

## Android 0.66 local test

/workspace/OmniLens-Studio-0.66.apk (code 66, SHA-256 4d491f59defcd867fb715325d681ce9cd9b7cab8ce2c7b3413c07aa51a6f511e). Continue on integration/android-0.48. Run apps/mobile/tests/studio.yaml on Android. Apply Noir, show original and verify the export thumbnail remains monochrome. Check cancellation retains the comparison view, then reopen a saved PNG and verify edits. Check landscape and large fonts. The thumbnail uses the preview bitmap before format conversion. Repeat Redmi crash cases and review Recent app exits. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending. About 27 MB free.

## Android 0.67 local test

/workspace/OmniLens-Studio-0.67.apk (code 67, SHA-256 8fbe38e5535109c6ebe4f141227a0898a3690990150785141cb30e4bd921e35c). Continue on integration/android-0.48. After 0.66 export preview work, test replacing Noir with Glacier after exposure and Match colors changes. Sweep 100%, 0%, 45%, cancel and check Noir remains. Apply and compare with export. Thumbnails use a 320 px maximum edge, so sharpening may differ. Portrait effects appear after Apply. Check picker responsiveness on Redmi and repeat earlier crash cases. Phase 7 open. No adb, Maestro or Xcode. Signed updater absent and redistribution review pending. About 13 MB free, reclaim generated cache space before rebuilding.

## Android 0.68 local test

/workspace/OmniLens-Studio-0.68.apk (code 68, SHA-256 0dcd78e2cb0b5a00aee442e87cb54240becda46327f0dc13e4effba070b06b42). Continue on integration/android-0.48. The adjusted preview from 0.67 now renders asynchronously. On Redmi drag Glacier rapidly with Match colors enabled, stop at 45%, compare with Apply and check cancellation while preparing a preview. Reopen a different filter and check for stale images. Repeat prior crash cases. No adb, Maestro or Xcode here. Phase 7 open. Signed updater absent and redistribution review pending. Moved generated npm cache from /tmp/ios-cache/_cacache to temporary /dev/shm/omni68.vz5oes/_cacache to make build space. About 384 MB free.

## Android 0.69 local test

/workspace/OmniLens-Studio-0.69.apk (code 69, SHA-256 c1d43319276d4033e3cb3e8f6ae158a3c031261f8872cb993a74bade42c94026). Continue on integration/android-0.48. After 0.68 background previews, run apps/mobile/tests/studio.yaml on Redmi. With color matching active set Glacier to 45%, tap Without filter, verify Apply and slider are disabled, then With filter to restore 45%. Check rapid toggles, cancel and reopen during rendering. Portrait remains post-Apply. Repeat 4K, AI Portrait, Open Photo and PNG readback. Phase 7 open. No adb, Maestro or Xcode. Signed updater absent and redistribution review pending. About 370 MB free.

## Android 0.70 local test

/workspace/OmniLens-Studio-0.70.apk (code 70, SHA-256 7a0a4598eede774c49926006aee934ca34c85f3ab9a3a90caa5dba32b308a91d). Continue on integration/android-0.48. After 0.69 comparison controls, check Filters on Redmi with Glacier at 45% and Match colors active. Scroll through all 13 rows, check None retains color adjustments and alternatives show full strength. Verify cancel, immediate reopen, selection before loading finishes and large fonts. Thumbnails cap the long edge at 96 px and exclude portrait effects. Repeat 4K, AI Portrait, Open Photo and PNG readback. Phase 7 open. No adb, Maestro or Xcode. Signed updater absent and redistribution review pending. About 355 MB free.

## Android 0.71 local test

/workspace/OmniLens-Studio-0.71.apk (code 71, SHA-256 2ed2aaa6e05a90fcbf317fbd89952bfdec11a461ccc586da7325b19a44fdf106). Continue on integration/android-0.48. Run apps/mobile/tests/camera.yaml on Redmi. The flow waits for camera startup, tests 2× when offered and applies Noir before comparison. Verify selected zoom highlights, overlay alignment and capture detail at 1×, 1.5× and 2× where available. Digital zoom can reduce detail. Retest 4K, portrait, import and PNG readback. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending. About 341 MB free.

## Android 0.72 local test

/workspace/OmniLens-Studio-0.72.apk (code 72, SHA-256 3f71f1100b3194fb6a56cc65bbaec5ccc09b0ecd1511c512ef676817d9b947f9). Continue on integration/android-0.48. On Redmi enable the reference overlay, voice and Auto shot. Change zoom and verify the old cue stops, score refreshes and Auto shot disarms. Re-arm and verify one capture after a fresh 600 ms hold at 95% with and without pinned angle. The timing check measures PixelCopy delivery delay, not sensor frame age. Repeat 4K, portrait, photo import and PNG readback. Phase 7 open. No adb, Maestro or Xcode. Signed updater absent and redistribution review pending. About 326 MB free.

## Android 0.73 local test

/workspace/OmniLens-Studio-0.73.apk (code 73, SHA-256 7b0c793b37e9ef04496f68de9814128ed6322e5e34d82fa48665907fbd58bffe). Continue on integration/android-0.48. After 0.72 zoom safeguards, arm Auto shot with a reference on Redmi, open a dialog or notification shade during the hold and dismiss it. Verify no capture on return, fresh cues and one capture only after re-arming and holding a 95% match for 600 ms. Test pinned and unpinned. Repeat 4K, portrait, import and PNG readback. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending.

## Android 0.74 local test

/workspace/OmniLens-Studio-0.74.apk (code 74, SHA-256 291071075ad4fe9327c18064adf2965325cc9e32b720599443bc0ffa769b2149). Continue on integration/android-0.48. On Redmi arm Auto shot with a reference and verify the top indicator switches from Match 95% to Hold steady as matching frames arrive. Test gaps over 350 ms, pinned angle drift, zoom and focus loss. Confirm the indicator clears after one capture. Check readability in landscape. Repeat 4K, portrait, import and PNG readback. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending.

## Android 0.75 local test

/workspace/OmniLens-Studio-0.75.apk (code 75, SHA-256 00bd946ec810516ca31fe2082a88cb1888e28b46e87feb8bda9af3234f8c137a). Continue on integration/android-0.48. On Redmi arm Auto shot with a low-detail reference and verify the clearer outlines prompt without capture. Use a detailed reference, pin an angle, drift away and return. Check the 0.74 indicator requires a fresh 600 ms hold. Repeat 4K, portrait, import and PNG readback. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending.

## Android 0.76 local test

/workspace/OmniLens-Studio-0.76.apk (code 76, SHA-256 2db3c71314b9e3523cf8b8abc378c9dcfef534c20b2179318db13a0a376ff8a0). Continue on integration/android-0.48. On Redmi enable offline English coaching. Test a sparse reference, then a detailed reference with a pinned angle. Verify angle drift interrupts Hold steady, alignment restores framing directions and voice pacing remains usable. Pinned HUD separates the framing percentage from angle guidance. Repeat 4K, portrait, import and PNG readback. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending.

## Android 0.77 local test

/workspace/OmniLens-Studio-0.77.apk (code 77, SHA-256 764a6b76eb5cd48830b3a5b83e79f07276d66fc84ac3f1fa3e8b2b0194fcd37d). Continue on integration/android-0.48. Test offline English coaching on Redmi with and without installed voice data. Check rapid toggle, background during startup, timeout and retry. Verify visual guidance and capture remain available after speech failure. Repeat 4K, portrait, import and PNG readback. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending.

## Android 0.78 local test

/workspace/OmniLens-Studio-0.78.apk (code 78, SHA-256 a20df75db7dd68d4742acdbca58f4661e3cc26904e52a5792cb04e3c3da97a6c). Continue on integration/android-0.48. Set KOTLIN_HOME=/dev/shm/omni-kotlin/kotlinc if available or follow apps/mobile/README.md. Three camera helpers migrated, 40 Java sources remain in apps/mobile/android. Continue Kotlin migration with JVM parity tests. Package the Kotlin runtime and notices before using features that require it. On Redmi verify max 2× zoom, JPEG orientation, thermal preview pacing, offline voice and previous crash cases. Phase 7 open. No adb, Maestro or Xcode here. Signed updater absent and redistribution review pending.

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
