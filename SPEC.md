Usage: Feed this entire document to Codex as your master specification (AGENTS.md / prompt file). Execute strictly phase-by-phase (Phase 0 → Phase 9). Do not skip phases, do not write placeholder stubs, and do not mark a phase complete until all automated verification gates pass.
You are acting as a Principal Staff Systems Architect, Graphics/Shader Engineer, Mobile & Web Lead, and Applied AI Engineer. Your mission is to design, implement, test, and package OmniLens Studio—a free, open-architecture, local-first, next-generation pro camera, spatial AR reference-guided framing coach, non-destructive RAW developer, studio portrait retoucher, layer compositor, neural 3D relighting & generative AI studio, and graphic design suite.
1. Zero Stubs or Fake Implementations: Never write // TODO: implement, dummy sliders that do not alter pixels, or mock AI buttons. Every UI control must be wired to real image-processing math, GPU shaders, or real local/BYOK inference models.
2. Phased Delivery with State Persistence: Create and maintain /PROGRESS.md in the repository root. After completing each phase, run all lint, typecheck, unit, and integration tests, record passing proof in /PROGRESS.md, commit cleanly, and proceed to the next phase.
3. 100% Free Core (Zero Paywalls, Zero Watermarks, Zero Credit Locks): All camera modes, RAW editing, framing overlays, LUTs, frequency-separation retouching, layer compositing, design templates, futuristic neural tools, and local on-device AI models must work completely free with no login wall and no export watermarks.
4. Honest Engineering for Cloud AI & Hourly Updates:
   - Compute Economics: Heavy generative and neural models (inpainting, outpainting, neural relighting, text-to-image, voice copilot) must run locally first (ONNX Runtime / WebGPU / CoreML / NNAPI / local ComfyUI bridge) with an optional BYOK (Bring Your Own Key) connector for external cloud APIs so users never face mandatory subscriptions.
   - Hourly Updates (App-Store Safe): Mobile OS stores forbid downloading executable binary code at runtime. Implement hourly updates via a dual-track system: (a) an hourly automated OTA Content & Shader Pipeline that publishes signed, hot-reloadable LUTs, presets, pose/framing guides, and design templates every 60 minutes without app-store review, and (b) an hourly Competitor Changelog & Feature-PR Pipeline that monitors public release notes and opens tested feature PRs in GitHub for safe deployment.
Every module in OmniLens Studio must directly eliminate the documented weaknesses of existing apps and turn them into core advantages:
Build a clean, modular monorepo so the same core math, shaders, and state graph power mobile, desktop, and web:
- Monorepo Tooling: pnpm workspaces + Turborepo + Cargo workspace (Rust).
- Shared Core Imaging & Physics Engine (packages/core-engine):
  - Rust + WebGPU (wgpu) / WGSL Compute & Fragment Shaders compiled to:
    - WebAssembly (wasm-bindgen) for Web/Desktop Studio.
    - Native FFI (uniffi / C-ABI) for iOS (Metal backend) and Android (Vulkan backend).
  - RAW Decoding: rawloader / LibRaw C-FFI binding producing linear 16-bit/32-bit float RGBA buffers.
  - Color Management: Linear Rec.2020 / ACEScg / Display P3 / sRGB working color spaces, ICC profile support, and native .cube 3D LUT tetrahedral interpolation.
- Hardware-Adaptive NPU/GPU AI Runtime (packages/ai-runtime):
  - onnxruntime-web (WebGPU FP16/INT8 + WASM SIMD) for web/desktop; onnxruntime-react-native (Apple Neural Engine via CoreML, Android NPU/DSP via NNAPI/QNN) for mobile.
  - Adaptive Compute Scheduler: Automatically selects optimal quantization (FP16/INT8) and tile size per device VRAM/NPU capability with checksum-verified lazy model downloads from open weights (zero server cost).
- Mobile App (apps/mobile):
  - React Native (Bare / Expo Prebuild) + TypeScript + react-native-vision-camera (Camera2 / AVFoundation RAW & manual controls) + @shopify/react-native-skia (120fps overlays & canvas) + ARKit/ARCore spatial bridge + react-native-reanimated + react-native-gesture-handler.
- Web & Desktop Studio (apps/studio-web):
  - Next.js (App Router) + TypeScript + Tailwind CSS + WebGPU Canvas + Three.js/WebGL2 (for 3D Depth Parallax & Gaussian Splat viewer) + IndexedDB/OPFS local project storage + optional Tauri wrapper for native desktop (Windows/macOS/Linux).
- Hourly Intelligence & OTA Service (services/hourly-updater):
  - Node.js / TypeScript scheduled via GitHub Actions cron (0 * * * *) + static JSON/CDN manifest hosted on GitHub Pages / Cloudflare R2 (free tier).
```
omnilens-studio/
├── PROGRESS.md
├── package.json
├── turbo.json
├── Cargo.toml
├── packages/
│   ├── core-engine/          # Rust + WGSL GPU pipeline, RAW decoder, LUT engine, physical optics, layer compositor
│   ├── recipe-schema/        # Zod/TypeScript non-destructive edit graph, layer tree, preset JSON, voice action AST
│   ├── ai-runtime/           # NPU/WebGPU scheduler + ONNX models: Pose, SAM2, LaMa, ESRGAN, Depth, Normals, Whisper
│   ├── framed-engine/        # Reference photo analyzer: Canny edges, pose skeleton, 3D AR target, alignment scorer, color transfer
│   ├── futuristic-lab/       # Neural 3D relighting, 3D depth parallax/splat viewer, voice/multimodal AI director
│   └── design-engine/        # Vector shapes, typography, text-behind-subject, carousel & smart resize
├── apps/
│   ├── mobile/               # React Native iOS/Android pro camera + Framed+ AR viewfinder + mobile studio
│   └── studio-web/           # Next.js WebGPU full Photoshop/Lightroom/Canva/Futuristic studio
├── services/
│   └── hourly-updater/       # Hourly competitor watcher, OTA pack builder, automated PR generator
├── assets/
│   └── ota-packs/            # Versioned signed LUTs, pose guides, shaders, and design templates
└── tests/
    ├── golden-images/        # Pixel-diff regression fixtures for shaders, optics & RAW pipeline
    └── e2e/                  # Playwright (web) + Detox/Maestro (mobile) test suites
```
Build a hardware-accelerated viewfinder (apps/mobile, with WebRTC camera fallback in apps/studio-web):
1. Full Manual Exposure & Focus:
   - Tactile rotary dials for ISO, Shutter Speed (1/8000s to 30s), Manual Focus (0.0–1.0 with real-time red/cyan/yellow Focus Peaking), White Balance (Kelvin 2000K–10000K + Green/Magenta Tint), and EV Compensation (-4.0 to +4.0).
   - Live RAW-calibrated RGB Histogram, Highlight Clipping Zebras, and Shadow Clipping Warnings.
2. Computational Photography (Overcoming Project Indigo's Limits):
   - Multi-Frame Burst Alignment & Merge: Capture configurable burst brackets (3–15 RAW frames), align via optical flow/homography, merge to suppress sensor noise while preserving fine micro-contrast and high dynamic range.
   - Background-Safe Durable Capture Queue: Persist raw capture buffers to disk immediately upon shutter press and process via foreground/background worker service so switching apps NEVER loses a shot.
   - Thermal-Aware Adaptive Buffering: Monitor device thermal state; seamlessly degrade burst count (e.g., 12 → 6 → 3 frames) instead of graying out or locking the shutter.
   - Dual Format Capture: Save 12/16-bit DNG + HEIF/JPEG with embedded SDR/HDR gain maps.
   - Telephoto Picture-in-Picture (PiP): Automatically display a mini full-frame locator box when zoom exceeds 5×.
3. 24FPS Cinematic & Macro Video (Overcoming Macro24FPS):
   - True 23.976 / 24.000 fps lock with 180° Shutter Angle Lock (1/48s), selectable flat/Log color profile, live 3D .cube LUT preview, manual focus-rack A→B keyframes, and automatic macro lens distance detection with visual distance nudge.
4. Precision Geometry & Angle HUD (Overcoming Angle Camera & CamGuide):
   - Live 3-axis IMU gyroscope readout displaying exact Pitch (tilt°), Roll (horizon°), and Yaw with haptic tick at 0.0° level.
   - Toggleable composition grids: Rule of Thirds, Golden Ratio Spiral, Golden Triangle, Center Crosshair, Diagonal, and Vertical Perspective Guide (flags converging building lines).
Make this a flagship signature feature that goes far beyond existing Framed/pose-overlay apps:
1. Frictionless Reference Ingestion:
   - Import from Pinterest URL (fetch high-res pin image via metadata/oEmbed parser), OS Share Sheet (share directly from Pinterest/Instagram into OmniLens), Clipboard Paste, Local Gallery, or the Built-In Inspiration Hub (searchable offline/OTA library of poses, flat-lays, street frames, couple shots, and product setups).
2. 4-Mode Live Viewfinder Overlay:
   - Ghost Mode: Translucent reference photo overlaid on live camera feed (0%–100% opacity slider).
   - Smart Outline Mode: Automatic Sobel/Canny edge extraction turning the reference photo into a crisp neon/white line drawing so the live scene remains unobstructed.
   - AI Skeleton & Subject Wireframe Mode: Run local MediaPipe/ONNX Pose (33 keypoints) + FaceMesh + Subject Segmentation on the reference image to render clean anatomical alignment guides.
   - Split / Blink Compare Mode: Hold-to-peek or 50/50 split wipe between reference photo and live camera.
3. Interactive Overlay Transforms:
   - Two-finger pinch-to-scale, rotate, pan, horizontal mirror/flip, aspect-ratio lock (9:16, 4:5, 3:4, 1:1, 16:9), and 1-tap Lock Overlay to prevent accidental shifts.
4. Real-Time AI Framing Match Coach (0–100% Score):
   - Continuously compare live camera frames against the reference photo across 4 weighted metrics:
     - Pose / Silhouette IoU & Keypoint Cosine Similarity (40%)
     - Subject Scale & Position Center-of-Mass (25%)
     - Horizon & Camera Pitch/Roll Match (20%)
     - Lighting Direction & Exposure Balance (15%)
   - Display concise, non-intrusive live HUD arrows: e.g., Move Back, Tilt Up 3°, Shift Left, Raise Chin.
   - Optional Auto-Shutter: Automatically trigger capture (with brief haptic + audio chime) when Framing Match Score holds ≥ 95% for 0.6s (ideal for solo tripod shoots).
5. 1-Tap Reference Look & Color Match:
   - Extract the reference photo's LAB color distribution, contrast curve, and white balance, generating an instant live Reference LUT that can be toggled on/off or fine-tuned in the RAW Lab.
Built in packages/core-engine using 32-bit float GPU shaders for zero-lag editing:
1. Edit Graph Architecture:
   - Every adjustment is stored as a serializable, reversible JSON operation tree (packages/recipe-schema). Original RAW/image files are never mutated.
   - Full branching Undo/Redo history, Snapshots, and Copy/Paste Edit Recipes across unlimited batch photos.
2. Complete Develop Pipeline:
   - Light: Exposure, Contrast, Highlights, Shadows, Whites, Blacks, Auto-Tone.
   - Tone Curves: Master Luma + individual R, G, B cubic spline curves with interactive control points.
   - Color: Temp, Tint, Vibrance, Saturation, 8-Channel HSL Mixer (Hue/Sat/Lum for Red, Orange, Yellow, Green, Aqua, Blue, Purple, Magenta), 3-Way Color Grading Wheels (Shadows, Midtones, Highlights + Balance/Blending).
   - Detail & Presence: Texture, Clarity, Dehaze, Sharpening (Amount, Radius, Detail, Masking), Luminance & Color Noise Reduction, Film Grain (Size, Roughness, Amount), Halation, Bloom.
   - Optics & Geometry: Distortion, Vignette, Defringe/Chromatic Aberration, Upright Auto-Perspective (Vertical/Horizontal/Aspect/Rotate/Scale), Crop with locked ratios.
3. 3D LUT Engine:
   - Parse and execute standard .cube (17³, 33³, 65³) 3D LUTs on GPU with tetrahedral interpolation, intensity slider, and live film-emulation gallery.
4. Local AI Selective Masking:
   - Instant local segmentation masks: Subject, Sky, Background, Person (Skin, Hair, Eyes, Lips, Teeth, Clothes), plus Linear Gradient, Radial Gradient, Luminance Range, Color Range, and Brush masks.
   - Support boolean mask math (Add, Subtract, Intersect, Invert) with feathering and per-mask full Develop adjustments.
Overcoming YouCam Perfect, Lensa, and Evoto without plastic skin or credit fees:
1. Frequency Separation Skin Engine:
   - Decompose skin mask into Low Frequency (color/tone) and High Frequency (pores/micro-texture) layers on GPU. Smooth uneven blotches in Low Frequency while retaining crisp natural pores in High Frequency.
2. Precision Retouching Tools:
   - Automated + brush-based Blemish/Acne Removal, Under-Eye Dark Circle Softening, Stray Hair Cleanup, Eyeglass Glare Reduction, Natural Eye Catchlight & Iris Clarity, and Subtle Teeth Whitening.
3. Batch Portrait Studio Mode:
   - Apply a saved retouching + color preset across an entire shoot folder with automatic per-face landmark adaptation, 100% locally and free.
Overcoming Photoshop, Adobe Firefly, Picsart, and Pixlr:
1. Multi-Layer Non-Destructive Canvas:
   - Unlimited raster, vector, text, shape, and adjustment layers; layer groups; opacity/fill sliders; clipping masks; alpha lock.
   - 16+ GPU Blend Modes: Normal, Multiply, Screen, Overlay, Soft Light, Hard Light, Color Dodge, Color Burn, Darken, Lighten, Difference, Exclusion, Hue, Saturation, Color, Luminosity.
   - Retouch & Warp Tools: Content-aware Heal/Patch, Clone Stamp, Liquify (Push, Bloat, Pucker, Reconstruct), Free Transform & Perspective Warp.
2. Local-First AI Tools (Zero Subscription):
   - 1-Tap Cutout / Background Removal: Local ONNX BiRefNet / MODNet / SAM 2 with hair-strand edge refinement.
   - Magic Object Eraser: Local ONNX LaMa inpainting with brush/lasso/tap-to-select object removal.
   - Super-Resolution Upscaler (2× / 4×): Local ONNX Real-ESRGAN with tiled memory management so high-res exports never OOM.
   - AI Depth Map & Lens Bokeh: Local Depth Anything V2 generating editable depth maps for realistic optical bokeh, foreground/background haze, and focal-plane shifts.
   - AI Sky Replacement: Automatic sky mask + horizon-aligned sky library + automatic foreground color/lighting relighting.
3. Pluggable Generative AI Bridge (Generative Fill / Outpaint / Text-to-Image):
   - Unified GenerativeProvider interface supporting:
     1. Local Mode (Free): Connect to local WebGPU diffusion or local user-hosted ComfyUI / Automatic1111 / Diffusers endpoint (localhost).
     2. BYOK Mode (Optional): User can plug in their own API key (Google Gemini / Imagen, Stability, OpenAI, Replicate, Hugging Face Inference) encrypted in local keychain/storage—zero markup, zero subscription from OmniLens.
Overcoming Canva and Picsart:
1. Smart Graphic Design Canvas:
   - Vector shapes, dividers, frames, drop shadows, glassmorphism cards, smart alignment snapping, and margin/safe-zone overlays for Instagram Reels, TikTok, YouTube Thumbnails, and Stories.
2. Typography & Text-Behind-Subject:
   - Full Google Fonts catalog + local .ttf/.otf import, variable font weight/tracking/leading, curved text, stroke/shadow/gradient fills.
   - 1-Tap Text Behind Subject: Automatically places text layers between the segmented foreground subject and background layer.
3. Carousels, Collages & Brand Kits:
   - Seamless Multi-Slide Carousel Builder (up to 10 linked artboards where images/elements span cleanly across slide seams and export as perfectly sliced frames).
   - Photo-Booth Strips & Scrapbook Collages with customizable borders, film sprocket frames, dates, and sticker cutouts created from any masked subject.
   - Brand Kits: Save unlimited custom palettes, font pairs, and watermark/logo assets.
4. Export Pipeline:
   - Lossless & web-optimized export: DNG, TIFF (16-bit), PNG, JPEG, WebP, AVIF, PDF (print CMYK-safe), MP4/MOV (H.264/HEVC).
   - 1-Click Smart Resize across social ratios with subject-aware auto-reframe. EXIF/GPS privacy strip toggle.
Push far beyond conventional photo apps with buildable, cutting-edge local-first neural & spatial technologies:
1. Spatial AR 3D Camera-Position & Pose Projection (Next-Gen Framed+):
   - Estimate relative camera focal length, elevation, and subject distance from the uploaded Pinterest reference photo.
   - On ARKit/ARCore-capable devices (with 2D fallback on older devices), project a 3D spatial bounding volume and floating virtual camera-target beacon in real world space so you can physically step into the exact 3D vantage point and angle of the reference shot.
2. Neural 3D Relighting & Virtual PBR Studio Lights:
   - Run local surface-normal estimation + Depth Anything V2 + intrinsic albedo decomposition to build a live 2.5D/3D PBR lighting buffer for any photo.
   - Let users drop, drag, and orbit multiple virtual 3D studio lights (Key, Rim, Neon Tube, Golden Hour Sun, Volumetric Beam) in 3D space with adjustable color temperature, falloff, specular sheen, and soft shadow casting—completely post-capture and 100% locally.
3. 3D Spatial Photo, Neural Re-Focus & Parallax Motion Export:
   - Convert any single 2D photo into a layered 3D depth-mesh / lightweight Gaussian-splat preview in WebGPU/Three.js.
   - Provide post-capture Virtual Aperture (f/0.95 to f/16) & Tap-to-Refocus, subtle Virtual Camera Orbit/Dolly, and 1-click export to smooth 3D Parallax Reels / Cinemagraphs (MP4).
4. Physical Cinema Optics & Analog Film Chemistry Engine:
   - Replace flat filters with GPU-simulated optical physics: Anamorphic 2× oval bokeh & horizontal blue/amber lens flares, Petzval swirly edge bokeh, wavelength-accurate chromatic dispersion, subsurface film halation (red-orange glow around specular highlights), and spectral density dye curves modeling classic analog film stocks.
5. Hands-Free Voice & Multimodal AI Director:
   - Local on-device speech-to-intent (whisper.cpp / ONNX Whisper tiny/base) + structured intent parser mapped directly to packages/recipe-schema actions.
   - In Camera Mode: Spoken coaching cues when shooting solo on a tripod ("Step left half a foot, tilt chin down, hold—capturing"), plus voice shutter ("Capture", "Lock focus", "Switch to 24fps macro").
   - In Studio Mode: Natural-language multi-step editing ("Make the shadows moody teal, add a warm rim light from the top right, put bold white serif text behind the subject, and export for Instagram 4:5")—every command compiles into inspectable, undoable edit-graph nodes.
6. Real-Time Neural Style & Lighting DNA Extractor:
   - Drop any 1–3 inspiration photos (film stills, magazine covers, Pinterest pins) to extract a reusable "Visual DNA Card" (color harmony, micro-contrast curve, grain structure, lighting angle, and bokeh profile) that can be applied to live camera capture or batch-edited across an entire album.
Implement services/hourly-updater to deliver continuous, safe hourly evolution:
1. Hourly Competitor & Trend Monitor (Cron: 0 * * * *):
   - Fetch public App Store/Play Store version metadata, RSS feeds, and official public changelogs for tracked photography/editing apps.
   - Diff against services/hourly-updater/state/known_features.json to detect newly shipped filters, camera modes, pose trends, or editing features.
2. Track 1 — Hourly Hot-Reloadable OTA Asset Packs (Live Every Hour):
   - Automatically generate, validate, sign (Ed25519), and publish manifest.json containing:
     - New .cube LUT packs, physical film profiles & shader presets (JSON recipe format).
     - New Framed+ pose wireframes, spatial framing blueprints & composition templates.
     - New Canva-style social carousel & collage layout templates.
   - Mobile and Web apps check manifest.json hourly (with ETag caching) and hot-load new assets silently in the background with zero app restart and full App Store compliance.
3. Track 2 — Automated Native Feature PR Generator (Safe Code Evolution):
   - When the hourly monitor detects a net-new native capability not yet in OmniLens Studio, it writes a structured RFC in roadmap/inbox/<slug>.md, generates a feature branch specification, and triggers a CI workflow that can run an AI coding agent + full test suite to open a reviewable GitHub Pull Request—never auto-pushing untested code to production.
- Palette: True OLED Black (#000000) for viewfinder and canvas surround; Deep Graphite (#0E1014) panels; Translucent Frosted Glass (rgba(20, 22, 28, 0.72) with backdrop-filter: blur(20px)) floating toolbars; High-Contrast Accents (#FF5A1F shutter/active indicator, #38BDF8 AI/neural masking indicator, #A855F7 futuristic 3D/relight tools, #22C55E Framed+ 95% match lock).
- Ergonomics: Thumb-reachable bottom arc controls on mobile; keyboard shortcuts matching Photoshop/Lightroom muscle memory (B brush, C crop, J spot heal, L 3D light tool, \ before/after, Cmd/Ctrl+Z undo) on desktop/web.
- Accessibility: WCAG AA contrast (≥ 4.5:1) for all labels, color-blind-safe peaking/zebra palettes, and full screen-reader labels.
- App Cold Launch to Live Viewfinder: < 1.2s
- Shutter Tap to Durable Queue Confirmation: < 150ms
- GPU Shader Slider Frame Time (4K preview): < 16.6ms (60fps minimum; 120fps target on ProMotion/LTPO)
- Framed+ AI Alignment Loop: ≥ 15–30 fps on-device without thermal throttling
- Neural 3D Relighting Interactive Orbit: ≥ 30 fps on WebGPU/Metal/Vulkan
- Peak Memory Ceiling (Mobile): < 450 MB via tiled GPU rendering for images > 12MP
Execute strictly in order. Do not begin Phase N+1 until Phase N passes its Verification Gate and is logged in PROGRESS.md.
- Initialize pnpm + Turborepo + Cargo workspace with TypeScript strict mode, ESLint/Prettier, clippy, and rustfmt.
- Define packages/recipe-schema (Zod schemas for edit recipes, layers, masks, LUTs, 3D lights, voice-action AST, Framed+ overlays, OTA manifests).
- Gate: pnpm lint && pnpm typecheck && pnpm test && cargo test all pass.
- Implement Rust + wgpu/WGSL shader graph: RAW decode → Linear/ACEScg space → Exposure/Tone/Curve/HSL/LUT/Detail/Physical Optics (Anamorphic/Petzval bokeh, halation, film chemistry) → Output sRGB/P3.
- Implement .cube 3D LUT parser + tetrahedral GPU interpolation + tiled high-res export.
- Compile both native FFI and WASM targets.
- Gate: Golden-image pixel-diff regression tests pass (PSNR > 45 dB vs reference outputs) + 4K shader benchmark < 16.6ms.
- Implement Pinterest URL / gallery ingestion, Canny edge extractor, local ONNX Pose/FaceMesh wireframe generator, and real-time 0–100% Framing Match Scorer + directional coaching cues.
- Implement Reference Photo → Auto-LUT & Visual DNA extractor.
- Gate: Unit + fixture tests verify accurate match scoring (> 90% on aligned test pair, < 40% on misaligned pair) and outline/color extraction.
- Implement multi-layer GPU compositor with 16 blend modes, masks, transform/warp, and frequency-separation skin engine.
- Integrate NPU/WebGPU Adaptive Compute Scheduler + local ONNX models: Background Removal, SAM2-style selective masking, LaMa object eraser, Real-ESRGAN 4× upscaler, and Depth Anything V2 bokeh.
- Implement pluggable GenerativeProvider (Local ComfyUI/WebGPU + encrypted BYOK cloud adapter).
- Gate: Automated tests verify blend-mode accuracy, mask boolean math, LaMa inpainting execution, and zero memory leaks under repeated 12MP runs.
- Implement vector canvas, snapping guides, Google Fonts + custom font loader, 1-tap Text-Behind-Subject auto-layering, multi-slide seamless carousel slicer, brand kits, and multi-aspect smart resize.
- Gate: Automated export tests verify pixel-exact carousel slices, vector/text rendering, and watermark-free exports across PNG/JPEG/WebP/PDF.
- Implement Neural 3D Relighting (normal-map + depth PBR virtual studio lights), 3D Depth Parallax / Virtual Aperture Refocus & MP4 parallax exporter, Spatial AR 3D camera-target projection math, and Local Whisper Voice/Multimodal AI Director compiled to recipe-schema operations.
- Gate: Automated shader/depth tests verify normal-map lighting stability, 3D parallax frame export, and deterministic voice-intent → edit-recipe AST compilation.
- Build the complete Next.js WebGPU Studio integrating Modules B (webcam Framed+ mode), C (RAW Lab + Physical Optics), D (Portrait), E (Layers + AI), F (Design/Carousels), and G (3D Relighting, 3D Parallax, Voice Director).
- Implement IndexedDB/OPFS local project persistence, Photoshop/Lightroom keyboard shortcuts, and batch export.
- Gate: Playwright E2E suite verifies importing a photo, applying RAW edits + 3D relighting + AI cutout + text-behind-subject + exporting without console errors.
- Build React Native iOS/Android app integrating Module A (Pro Camera, Manual Dials, RAW Burst Queue, 24FPS Macro, 3-Axis Angle HUD), Module B + G1 (Live Framed+ Pinterest Overlay, Spatial AR 3D Target, Voice Coaching & Auto-Shutter), and Mobile Studio (Modules C–G via native Rust FFI + Skia).
- Implement background-safe capture persistence and thermal-aware throttling.
- Gate: Typecheck, Jest unit tests, native iOS/Android build checks, and Maestro E2E flows pass.
- Build the hourly GitHub Actions workflow (0 * * * *), competitor changelog monitor, Ed25519-signed OTA manifest & pack builder (LUTs, film chemistry profiles, pose guides, templates), and automated RFC/PR generator.
- Wire the OTA manifest sync client into both apps/mobile and apps/studio-web with signature verification and offline fallback.
- Gate: Dry-run of hourly pipeline generates a valid signed manifest.json, clients hot-load a new preset/pose pack without restart, and signature tampering is rejected.
- Run full performance profiling against all Section 4 budgets, verify zero watermarks/paywalls/hardcoded secrets, verify EXIF privacy stripping, and write complete README.md, ARCHITECTURE.md, and DEPLOY.md.
- Gate: 100% green CI across Rust, Web, Mobile, Futuristic Lab, and Hourly Updater; release artifacts built and verified.
Begin immediately with Phase 0. Inspect the current workspace, initialize the monorepo structure, create PROGRESS.md, implement packages/recipe-schema with full unit tests, run all verification commands, and report exact pass/fail results before proceeding to Phase 1.