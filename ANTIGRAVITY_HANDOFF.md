# OmniLens Studio · Antigravity handoff

Open this directory as the project root. Read SPEC.md (original request) and PROGRESS.md first. Preserve the ordered phase gates and commit each verified phase. Prioritize an installable APK and hourly refresh of every content category within that sequence. Never claim unmeasured performance.

Use Node 24, pnpm 11.25.0 and stable Rust with rustfmt and clippy. Run:

```sh
pnpm install --frozen-lockfile
pnpm lint && pnpm typecheck && pnpm test && cargo test
cargo fmt --check && cargo clippy --all-targets -- -D warnings
```


This Cloud machine lacks /dev/dri. Use a hardware GPU for the 4K benchmark. Android SDK, JDK and iOS device testing remain to be configured. No signing keys are included. Manifest validation only checks structure. Implement Ed25519 verification, replay protection, offline fallback and tamper tests before enabling OTA. Include all asset categories listed in SPEC.md lines 155–165. Route code changes through tested PRs.

## Resume point

GitHub main is https://github.com/Akshith1560/omnilens-studio. Clone the current remote to continue.

Phase 0 covers the workspace and schema contracts only. Start Phase 1 after confirming the gate in PROGRESS.md. Add packages/core-engine to the Cargo workspace, implement the linear imaging pipeline and verify CPU reference fixtures against GPU output. See SPEC.md lines 179–182 for the complete gate. No APK, mobile app, production asset packs or release pipeline exist yet. Empty directories reserve paths only.

An hourly ChatGPT task is scheduled against the Cloud workspace. It cannot see edits made only in a separate local Antigravity checkout. Reconcile changes before pushing from either copy.
