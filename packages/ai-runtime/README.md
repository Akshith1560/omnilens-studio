# Local landmark inference

The two ONNX models are fetched only on demand. URLs and SHA-256 pins are in index.ts. For offline inference supply the model bytes directly. To exercise both sessions in Node, place the pinned weights in a directory as pose.onnx and mesh.onnx. Run MODELS=/absolute/path pnpm test --force. Without this directory the two external model tests skip.

Supply a 256 × 256 normalized float RGB crop of the person or face. Coordinates returned by infer are relative to that crop. Use confidence to reject absent subjects. Call dispose when finished. This API does not detect and track multiple people or automatically find face crops.

## Image models

The imaging API accepts a matching square RGBA tile and returns an 8-bit mask, depth plane or RGBA result. Supply local model bytes for offline use. Otherwise the first call to imaging fetches weights from the pinned Hugging Face path, checks the digest and starts a local ORT WASM session. No photo is uploaded. Reuse the returned session and await dispose() after the final frame. Large model sessions should run one at a time in a worker.

| File in MODELS | Input | Output |
|---|---|---|
| cutout.onnx | 320 × 320 | U²-Netp foreground |
| depth.onnx | 518 × 518 | Depth Anything V2 relative depth |
| upscale.onnx | 128 × 128 | Real-ESRGAN 512 × 512 |
| lama.onnx | 512 × 512 plus binary mask | LaMa fill with unmasked pixels preserved |

Model URLs and SHA-256 checksums are in imaging.ts. The select function selects a connected foreground component. It does not run SAM2. Refocus uses relative depth, a focus level from 0 to 255, and aperture radius in pixels.

The ComfyUI provider expects an API workflow with a positive text node and an output image. The optional BYOK provider expects a user-selected HTTPS endpoint accepting JSON prompt and returning image bytes. It encrypts the token in memory with a non-extractable key supplied by the caller. No provider runs automatically.
