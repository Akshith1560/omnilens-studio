# OmniLens Studio · Resume Phase 7

The Cloud checkout at /workspace/omnilens-studio incorporates GitHub main through 331ffb8. The Phase 7 checkpoint is local. Preserve concurrent edits and check git status and remote history before merging. Do not publish incomplete mobile work. Read SPEC.md and PROGRESS.md. Phases 1–6 passed their recorded gates, including the amended software GPU gate. Hardware 4K timing remains unverified.

The latest test build is /workspace/OmniLens-Studio-0.3.apk, ARM64 versionCode 3, SHA-256 f98f171d74abc0dd09db5d8abefbfc3fcf31fc785452e02655eaba3344a737fe. The previous test certificate was reused. No private key is in the archive.

Use apps/mobile/README.md for build and test commands. Run native Xcode and Android Maestro checks before advancing. The draft mobile verification workflow has not run. Verify 1× default and 2× maximum on Redmi Note 14 5G against stock-camera detail. Confirm original JPEG preservation separately from 1600-pixel PNG previews. Check portrait inference on device after the LiteRT upgrade.

Remaining work includes RAW burst persistence, background interruption tests, fuller mobile studio integration, spatial targets, voice guidance, auto-shutter and iOS feature parity. Android is native Java/Rust and the separate Expo client stays unzoomed. Do not enable Phase 8 hourly delivery until Phase 7 passes. The scheduled Cloud task does not deliver content to installed apps.
