# Browser studio

Use Node 24, pnpm 11.25, Rust stable with wasm32-unknown-unknown and wasm-bindgen-cli matching Cargo.lock (0.2.131). From the repository root run pnpm install --frozen-lockfile. Then in this directory run:

```sh
bash prepare.sh
pnpm build
pnpm start
```

Use HTTPS or localhost with WebGPU. All assets in public/engine are generated. Rerun prepare.sh after engine or ONNX changes. For headless testing set CHROMIUM to the Chromium binary and MODELS to a folder containing depth.onnx and cutout.onnx as described in packages/ai-runtime. Run pnpm test after building. Without MODELS the app attempts network weight downloads.

Open DNG or standard images. RAW decoding targets integer Bayer files. Raster previews and their exports are scaled to at most 2600 pixels on the long side. The RAW path requires a frame small enough for the browser GPU storage limit. Backslash toggles before, L opens lighting, Ctrl/Cmd+Z undoes and Shift+Ctrl/Cmd+Z redoes. The title is behind a foreground when AI cutout and Text behind subject are both checked. The webcam is requested only on Start camera. Saved projects use the latest original and adjustments in IndexedDB. References, undo stacks and batch lists do not persist. Check browser permissions for multiple downloads.
