# OmniLens Studio · Resume Phase 7

The Cloud checkout at /workspace/omnilens-studio incorporates GitHub main through 331ffb8. The Phase 7 checkpoint is local. Preserve concurrent edits and check git status and remote history before merging. Do not publish incomplete mobile work. Read SPEC.md and PROGRESS.md. Phases 1–6 passed their recorded gates, including the amended software GPU gate. Hardware 4K timing remains unverified.

The latest test build is /workspace/OmniLens-Studio-0.4.apk, ARM64 versionCode 4, SHA-256 3ff5b28b72abe53b8c45842dfcdf89ad6a6103ebc1dbebc44fb00639b27f3396. The previous test certificate was reused. No private key is in the archive.

Use apps/mobile/README.md for build and test commands. Run native Xcode and Android Maestro checks before advancing. The draft mobile verification workflow has not run. Verify 1× default and 2× maximum on Redmi Note 14 5G against stock-camera detail. Confirm original JPEG preservation separately from 1600-pixel PNG previews. Check portrait inference on device after the LiteRT upgrade.

Remaining work includes RAW burst persistence, background interruption tests, fuller mobile studio integration, spatial targets, voice guidance, device validation of auto-shutter and iOS feature parity. Android is native Java/Rust and the separate Expo client stays unzoomed. Do not enable Phase 8 hourly delivery until Phase 7 passes. The scheduled Cloud task does not deliver content to installed apps.

On the Redmi, select Camera → Pro → Choose reference, return to the viewfinder and tap Auto shot. Check that Cancel auto and backgrounding prevent capture. Verify one shot per arming after matching visible outlines. Android currently compares edges only. The web engine has separate weighted framing metrics. Test both bright and dim scenes before relying on the threshold.
