# Phase 7 device checks

The standalone Android studio lives in android/. The older packages/core-engine/android remains a separate engine harness. Use the Linux tools and absolute paths described in the root README. Run bash apps/mobile/android/build.sh from the repository root, then bash apps/mobile/tests/verify-android.sh. The default Rust profile is release. PROFILE=debug selects a development build. Both use a test certificate. To install updates over earlier builds, supply the same TEST_KEY path and KS_PASS outside Git. LiteRT and the segmentation model are pinned by SHA-256.

For OmniLens Android builds from 0.78 onward, unpack the [Kotlin 2.2.21 compiler](https://github.com/JetBrains/kotlin/releases/download/v2.2.21/kotlin-compiler-2.2.21.zip) and export `KOTLIN_HOME` pointing to its `kotlinc` directory. Verify the compiler ZIP SHA-256 against `a623871f1cd9c938946948b70ef9170879f0758043885bbd30c32f024e511714`. Build and test scripts use Kotlin 2.0 language and metadata compatibility for D8 8.6.2. Camera zoom, rotation, thermal pacing, exposure compensation, reference masks, white balance, capture deadlines, focus peaking, framing, metering, angle targeting, preview pixels, codec probing, thermal status and the native Develop binding use Kotlin with JVM entry points for existing Java callers. The current APK does not bundle the Kotlin standard library. Keep the runtime dependency check in place when migrating further modules.

On Android 10+ original camera JPEGs go to Pictures/OmniLens. Edited PNGs use previews up to 1600 pixels. Android 9 saves originals to app-specific Pictures. Test Camera with permission granted and denied. Check the 1× default, hardware-limited 2× maximum, JPEG dimensions and EXIF orientation. Compare fine detail against the stock camera on the same scene. The cap cannot guarantee lossless zoom. Verify macro availability, angle readout, guide alignment, portrait cutout and backgrounding. Run maestro test apps/mobile/tests/camera.yaml with an attached test device. The test saves a photograph.

The separate Expo iOS client uses the unzoomed camera. In ios-client run npm ci, npm run typecheck and npm test. Native simulator compilation requires macOS and Xcode. The two clients do not yet share all features.

### Android 0.10 test build

Choose **Filters** in Studio, select a look, set strength and tap **Apply**. **None** removes only the filter. **Reset** also clears portrait effects and slider edits. Filters affect the edited preview and PNG export. A camera JPEG stays unfiltered.

Choose **Camera → Overlay → Gallery** for any saved photo, or **Paste Pinterest link** for a public HTTPS pin.it, pinterest.com or i.pinimg.com URL. The importer contacts Pinterest only on request, follows up to seven requests, checks each host, and limits page and image downloads to 2 MiB and 8 MiB. Private pins, sites requiring JavaScript, some regional domains or blocked previews may require a saved reference. No Pinterest login is needed in the app.

Select **Photo overlay**, **Outline** or **AI person only**. Reopen Overlay to change opacity or clear the guide. AI masks run locally on the reference image. The framing score and auto shot compare full reference edges in every mode. The guide is never included in camera JPEGs. Zoom stays capped at 2×.

### Android 0.11 overlay controls

After loading a reference, choose **Camera → Overlay → Split compare**. In 0.39 choose Left, Right, Top or Bottom for the reference. Drag sideways for Left or Right, or vertically for Top or Bottom. The opposite side shows the live camera. Split starts halfway and uses full opacity. Choose Photo overlay, Outline or AI person only to restore the previous opacity.

**Mirror reference** flips the guide and its scoring target horizontally. **Undo mirror** reverses it. Loading a new reference resets both split and mirror. The coach uses the full target even when the divider hides part of it. These controls do not change the camera JPEG.

### Android 0.12 smart outline

Load a photo from Gallery or Pinterest, then tap **Camera → Overlay → Outline**. The guide uses Canny edge detection on the reference at up to 1024 pixels on its longest side. For a faint guide, raise overlay opacity. If there are no clear lines the camera keeps the photo visible. Switching styles or clearing the reference discards any pending outline result. The framing score and auto shot still use the smaller 96 × 128 edge maps.

### Android 0.13 reference position

With a reference loaded in Photo overlay, Outline or AI person only, pinch to enlarge the guide up to 2× and drag to position it. Pan stops at the image edges. Camera zoom is separate. Adjusting the guide cancels auto shot and pauses scoring until release. Use Overlay → Lock position to prevent gesture changes. Reset position restores the original scale and center while keeping the mirror setting. Split compare still uses dragging for its divider. Loading another reference resets position and unlocks gestures.

### Android 0.14 reference rotation

Twist two fingers on a photo, outline or AI person guide to rotate around the reference center. Release within 2° of a quarter turn to snap to it. A rotated guide is cropped to fill the frame, so some reference detail can move outside the view. The framing target rotates with the guide. Lock position disables rotation, pinch and pan. Reset position also clears rotation. Split compare keeps its divider gesture. Camera zoom and the original JPEG are independent of the guide.

### Android 0.15 frame guides

Open Camera → Overlay → Ratio with or without a reference. Choose 9:16, 4:5, 3:4, 1:1 or 16:9. The dimmed margins fall outside the scoring area. Grid toggles the thirds lines independently. Changing ratios disarms auto shot. Choose Full preview to remove the margins. Guides apply to the current camera session and preserve the uncropped JPEG.

### Android 0.16 preview exposure meter

In Camera → Pro choose Show preview RGB meter. Orange stripes flag pixels with any channel at 250 or higher. Cyan dots flag pixels with all channels at 5 or lower. High and Low show percentages inside the frame guide. The 64-bin RGB histogram uses square-root scaling. Estimates use the 96 × 128 camera preview sample at up to five updates per second. Camera processing can change these values relative to RAW. The overlay is excluded from the JPEG.

### Android 0.17 manual focus and peaking

Choose Camera → Pro → Manual focus on supported cameras. The upper slider runs from far (0%) to the closest reported lens setting (100%). Pro → Restore autofocus returns to automatic lens control. Manual focus exits macro mode. Pro → Focus peaking highlights strong edges in red, cyan or yellow with or without the RGB meter. Exposure warnings take priority. The 96 × 128 preview sample updates up to five times per second and cannot confirm fine detail or lens accuracy.

### Android 0.18 manual exposure

In Camera → Pro → ISO and shutter speed, choose both values and tap Apply. The available settings depend on Camera2 sensor limits. Manual exposure exits macro mode and disables AE lock and exposure compensation. Select Auto exposure in the same dialog to restore those controls. Preview exposure is limited to 1/15 s. Longer still exposures can look brighter than the preview and its histogram suggests. Keep the phone steady until capture completes.

### Android 0.19 white balance

Camera → Pro → White balance lists presets reported by the current camera. For consistent color across changing compositions, select Automatic, let the preview settle, then choose Lock auto white balance if available. Select Automatic to release it. These settings apply to both preview and JPEG requests. Manual Kelvin and tint controls remain pending.

### Android 0.20 exposure compensation

With automatic exposure active, the EV slider follows the supported Camera2 step and range up to ±4 EV. On cameras with asymmetric limits, zero may be off center. Tap 0 EV to reset. Pro → Automatic also resets compensation. Manual exposure and cameras without compensation support disable the slider.

### Android 0.21 editing and export

After capturing with a Gallery or public Pinterest reference, tap **Match colors** in Studio. Start at 60%, adjust strength, then Apply. Choose Off to remove the look or Replace for another photo. Without a camera reference, Match colors opens the image picker. A reference contributes six CIELAB statistics from the whole image, independent of its overlay position. Studio generates a 17 × 17 × 17 color lookup table on device. It matches overall color and contrast after capture. Local lighting, composition and subject differences can affect the result.

Undo and Redo retain up to 50 edits in memory, including filters, color profiles, sliders, portrait modes and reset. Opening a new photo starts a fresh history. **Export** replaces Save PNG. It writes the edited preview up to 1600 pixels on the long edge, even during original comparison. PNG supports lossless transparency, WebP uses quality 95 and JPEG uses quality 95 with white behind transparent areas. Save changes before leaving Studio. A process restart can discard an editing session.

### iOS guide controls

Choose Guide, then Mirror or Split. Drag the divider or use accessibility increments. The button labeled Full cycles through five framing ratios. The preview remains at 1×. The grid and shaded margins are visual guides and leave the camera file uncropped.

### Android 0.22 source-size PNG

For a photo larger than the preview, choose Export → PNG • source size. The app reopens the source, applies the current sliders, reference look and filter in strips and offers the save picker. It needs access to the original and memory for a full decoded bitmap. The limit is 16 million pixels and 16,384 pixels per side, subject to available heap. Portrait effects, JPEG and WebP remain preview-only. The preview PNG remains available if memory is low.

### Android 0.23 source-size JPEG and WebP

Export now offers source-size JPEG and WebP alongside PNG for eligible photos larger than the preview. The 16 MP and 16,384 pixel side limits remain. JPEG composites transparency onto white. WebP keeps alpha and requires more available heap. Both use quality 95 and lossy color compression. Use PNG for lossless output. Portrait effects still require preview export.

### Android 0.24 source-size portrait effects

Once AI Portrait succeeds, Export offers source-size PNG, JPEG and WebP for eligible images up to 16 MP. Cutout uses transparency in PNG and WebP and a white background in JPEG. Blur and Color pop retain foreground detail from the reopened photo. All three reuse the preview mask, so fine hair and boundary precision remain limited by the 256 × 256 segmentation model. Memory checks still apply.

### Android 0.25 thermal controls

Reference analysis requests samples every 66 ms under normal conditions, 100 ms at light thermal status and 250 ms at moderate status. Android 9 uses a 200 ms fallback. Actual performance depends on hardware. Severe heat pauses camera analysis and disarms auto shot. Analysis resumes after cooling, but auto shot needs explicit rearming. Wait for cooling before starting a 4K benchmark, Studio portrait inference or source-size export.

### Android 0.26 diagnostics

Open Studio → Diagnostics → Recent app exits on Android 11 or newer. Android may report up to five matching failures from the latest 32 process exits, including previous builds. The report shows timestamps, the affected process and Android's reason. No photo data or crash traces are uploaded. A worker event alone cannot identify which operation failed. Run 4K test is now in the same menu.

The APK build strips the packaged Rust library only. The unstripped Cargo output remains available for debugging. The build compares dynamic exports and verifies both JNI entry points before packaging.

### Android 0.27 angle guide

Point the rear camera, then select Camera → Pro → Pin camera angle. Turn toward the amber marker. Near the target, rotate the phone until the tick points up. The marker turns teal when direction and roll are each within 2°. Select Clear camera angle to return to the angle readout. The pin lasts for the camera session and needs a rotation vector sensor. It tracks orientation only. Translation, depth and automatic reference pose estimation are not included. Auto shot still uses edge matching independently.

### Android 0.28 pinned Auto shot

Load a reference, optionally pin the desired camera angle under Pro, then tap Auto shot. With a pin, the 600 ms hold requires both a 95% edge match and direction and roll within 2°. Missing or stale angle data resets the hold. Without a pin only the edge match is required. Auto shot requests a brief Android focus sound and haptic when triggered. These cues do not confirm a successful save. Manual capture stays available.

### Android 0.29 capture interruptions

When the camera closes, Studio checks once for an already queued JPEG before releasing the reader. If no photo has arrived, a capture interrupted by backgrounding can still be lost. Wait for saving to finish. A missing camera response triggers a preview restart after 15 seconds plus the requested manual exposure duration. No automatic retake occurs. Pro → Recover pending JPEG remains available for staged files.

### Android 0.30 selective recovery

Camera → Pro → Recover pending JPEG lists staged photos by time and file size. Choose one to retry its save. Failed and unselected items remain staged. If the chosen photo has already been recovered, no other photo is substituted. Partial files and captures lost before staging cannot be recovered this way.

### Android 0.31 verified capture writes

Before publishing a new camera JPEG, Studio rereads the destination and compares it byte for byte with the staged capture. If verification fails, use Camera → Pro → Recover pending JPEG to retry. On Android 9 an existing same-name file is reused only if its bytes match. This check adds one readback per save and applies to camera JPEGs only.

### Android 0.32 export verification

Studio compares SHA-256 digests of the encoded output and the file reopened after closing the writer. “Saved and verified” confirms matching bytes at that point. It does not confirm cloud sync or visual quality. If the provider denies readback, open the file in Files to check it. If bytes differ or the write fails, retry in a new file. Keep the editor open until you confirm the export. Unlike staged camera captures, failed edits are not queued for automatic recovery.

### Android 0.33 pending exports

Starting in 0.57, Studio stages the encoded image in private app storage before opening the save picker. Cancelling a new save removes its temporary copy. Cancelling Save again or Check saved file preserves the existing recovery copy. If verification fails or the provider cannot be read, check Files before retrying to avoid duplicates. In Export → Pending exports choose a copy by format, time and size. Save again selects a new destination without re-encoding. Discard removes only that private copy. Verified exports are removed from the queue. Staging requires space for the encoded file. Interruptions before staging completes cannot be recovered, and clearing app data removes pending copies. The queue preserves exported images, not editable sessions.

## Android 0.40 AI silhouette

Load a reference from Gallery or a public Pinterest link under Camera → Overlay. Select AI silhouette to trace the person in turquoise while leaving the live view visible. Adjust opacity in Overlay. If the model cannot isolate a boundary, the photo remains visible. The framing coach still compares the full reference.

## Android 0.41 camera guide colors

After loading a reference, select Camera → Overlay → Outline color. Choose turquoise, white, black, yellow, magenta or white with a black border. The color applies to Outline and AI silhouette for the current camera session. Starting in 0.42, AI silhouette and AI person only reuse one successful person mask in memory. Selecting or clearing a reference drops the mask. A failed detection can be retried. Increase overlay opacity for more contrast.

In Android 0.43, switching between AI person only and AI silhouette during detection keeps the current request running. The latest style and silhouette color apply when detection finishes. Switching to a non-AI guide cancels the pending request.

In Android 0.44 reopen Camera → Overlay while a Gallery or Pinterest reference loads and tap Cancel import to keep the existing guide. Selecting another reference supersedes the pending request. A blocked network read or decode may take time to return.

Android 0.45 separates reference loading from guide rendering. One blocked import can be bypassed. If both import workers are blocked, only the latest pending selection waits for a free worker.

Android 0.46 caps a camera reference at 1024 pixels on its long edge, or 768 if another decode is still running. A decoder memory error triggers one half-size retry unless cancelled. Pinterest retries reuse downloaded bytes. The limit applies only to reference images and leaves camera JPEG dimensions unchanged.

Android 0.47 accepts a pasted caption with one public HTTPS Pin link under Camera → Overlay → Paste Pinterest link. Use a single link per message. Preview selection prefers Open Graph images and falls back to Twitter Card images hosted on i.pinimg.com. For private pins use Gallery.

### Android 0.48 device regression checks

With the 0.48 test APK installed and the phone cool, run `maestro test apps/mobile/tests/native-jobs.yaml`. It launches the built-in chart, records the 4K result, expects the portrait worker to report no person, then checks that Noir and the export dialog still work. A displayed median confirms completion only. Inspect the screenshot for the hardware timing gate (<16.6 ms). A timeout, thermal warning or worker error requires investigation. Repeat portrait with a real person and verify an exported file manually. The separate camera flow takes a photograph.

### Android 0.49 exit history

After an unexpected quit, reopen Diagnostics → Recent app exits on Android 11+. Check the timestamp, process, reason and last reported task. Android may omit or rate-limit task updates. A label can be stale. The app supplies a fixed operation token and, starting in 0.50, a numeric build code when available. It includes no photo, filename or URL. Older builds may lack labels.

In 0.50 compare Installed build with the build beside each reported task. Last PSS is the most recent Android memory sample for that process, including its proportional share of shared memory. It can predate the exit and does not indicate peak usage. Missing samples are omitted.

### Android 0.51 preview rendering

Editor filters and portrait effects now process strips of one mutable preview copy. Compare cutout edges, blur and color pop with source-size exports. Preview and export resolutions can differ. Check transparent PNGs and undo after combining filters with portrait modes.

### Android 0.53 WebP export

On Android 11 or later choose WebP lossless to avoid additional lossy compression of the rendered pixels. Choose the source-size entry when available to retain source dimensions. Preview export keeps the displayed dimensions. Both WebP modes use .webp and appear separately under Pending exports. Android 9 and 10 retain lossy WebP and can use PNG for lossless output.

### Android 0.54 lossless diagnostic

On Android 11+ open Diagnostics → Test lossless exports. The app encodes and decodes a generated 256 × 129 chart in memory using the same PNG and WebP lossless encoder settings as Export. It checks dimensions, alpha and visible RGB against the Android bitmap. Fully transparent RGB is ignored. This does not test file providers or large images. Run maestro test apps/mobile/tests/lossless.yaml on a compatible phone.

### Android 0.55 saved file checks

For an unverified save, open Export → Pending exports, select the recovery copy, tap Check saved file and select the existing image. The app reads the file without changing it. An exact byte match removes the private recovery copy. A mismatch or read failure keeps it. Re-encoded copies may look identical and still differ.

### Android 0.56 recovery previews

Select a pending export to see a thumbnail and dimensions when available. Save again and Check saved file remain available if thumbnail decoding fails. Discard asks for confirmation. Keep retains the private copy. Discard never removes an external save.

### Android 0.64 diagnostics

Open Studio diagnostics → Recent app exits to review the installed build, Android API level, available exit records and last 4K attempt. Android versions before 11 lack exit history. Review timestamps before choosing Share text. The system chooser receives the displayed text only. Close the report with Done to keep it local.

For the 0.82 Kotlin sampler, run `bash apps/mobile/tests/verify-sampling.sh` with ECJ and KOTLIN_HOME from the Android setup. The uniform-color Bitmap double is host-only. Run verify-android.sh against the packaged APK as well. Kotlin compilation reads ReferenceLook.java, Filters.java and EditHistory.java for type information, then ECJ builds those Java classes.
