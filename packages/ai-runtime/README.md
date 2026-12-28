# Local landmark inference

The two ONNX models are fetched only on demand. URLs and SHA-256 pins are in index.ts. For offline inference supply the model bytes directly. To exercise both sessions in Node, place the pinned weights in a directory as pose.onnx and mesh.onnx. Run MODELS=/absolute/path pnpm test --force. Without this directory the two external model tests skip.

Supply a 256 × 256 normalized float RGB crop of the person or face. Coordinates returned by infer are relative to that crop. Use confidence to reject absent subjects. Call dispose when finished. This API does not detect and track multiple people or automatically find face crops.
