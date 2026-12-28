#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p public/engine
cargo build --locked --target wasm32-unknown-unknown -p core-engine
wasm-bindgen --target web --out-dir public/engine ../../target/wasm32-unknown-unknown/debug/core_engine.wasm
cp ../../packages/core-engine/render.mjs public/engine/
cp ../../packages/ai-runtime/node_modules/onnxruntime-web/dist/ort-wasm-simd-threaded*.{wasm,mjs} public/engine/
