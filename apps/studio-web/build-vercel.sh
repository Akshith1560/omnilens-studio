#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
rustup target add wasm32-unknown-unknown
# Match Cargo.lock and verify the Linux CLI before running it.
tools=$(mktemp -d)
trap 'rm -rf "$tools"' EXIT
release=wasm-bindgen-0.2.131-x86_64-unknown-linux-musl
curl -fsSL "https://github.com/wasm-bindgen/wasm-bindgen/releases/download/0.2.131/$release.tar.gz" -o "$tools/bind.tar.gz"
tar xzf "$tools/bind.tar.gz" -C "$tools" --strip-components=1 "$release/wasm-bindgen"
echo "0b63180ed8a197a600c71eac02812f2e3157c0e14b28c11b952c047a04eb8549  $tools/wasm-bindgen" | sha256sum -c -
PATH="$tools:$PATH" bash prepare.sh
pnpm build
