import * as ort from "onnxruntime-web";
export const models = {
  pose: [
    "https://huggingface.co/opencv/pose_estimation_mediapipe/resolve/main/pose_estimation_mediapipe_2023mar.onnx",
    "9d89c599319a18fb7d2e28451a883476164543182bafca5f09eb2cf767ed2f3f",
  ],
  mesh: [
    "https://huggingface.co/astaileyyoung/FaceMeshONNX/resolve/main/mesh.onnx",
    "c334c26b128dfc709da0f353c6157ac340b785f5f25cdab5dbea12bbea243172",
  ],
} as const;
export type Point = { x: number; y: number; visibility: number };
export async function verified(bytes: Uint8Array, expected: string) {
  const hash = await crypto.subtle.digest("SHA-256", new Uint8Array(bytes));
  if (
    Array.from(new Uint8Array(hash), (x) =>
      x.toString(16).padStart(2, "0"),
    ).join("") !== expected
  )
    throw Error("Model checksum mismatch");
  return bytes;
}
export async function landmarks(kind: keyof typeof models, local?: Uint8Array) {
  const [url, digest] = models[kind];
  const weights = await verified(
    local ?? new Uint8Array(await (await fetch(url)).arrayBuffer()),
    digest,
  );
  ort.env.wasm.numThreads = 1;
  const session = await ort.InferenceSession.create(weights, {
    executionProviders: ["wasm"],
  });
  return {
    dispose: () => session.release(),
    async infer(rgb: Float32Array) {
      if (rgb.length !== 256 * 256 * 3)
        throw RangeError("Expected normalized 256 square RGB crop");
      const input = new ort.Tensor("float32", rgb, [1, 256, 256, 3]);
      const out = await session.run({ [session.inputNames[0]!]: input });
      try {
        const values = out.Identity!.data as Float32Array;
        const pose = kind === "pose";
        const logit = Number(out.Identity_1!.data[0]);
        const sigmoid = (x: number) => 1 / (1 + Math.exp(-x));
        const confidence = pose ? logit : sigmoid(logit);
        const points = Array.from({ length: pose ? 33 : 478 }, (_, i) => {
          const j = i * (pose ? 5 : 3);
          return {
            x: values[j]! / 256,
            y: values[j + 1]! / 256,
            visibility: pose
              ? sigmoid(values[j + 3]!) * sigmoid(values[j + 4]!) * confidence
              : confidence,
          };
        });
        return { confidence, points };
      } finally {
        input.dispose();
        Object.values(out).forEach((t) => t.dispose());
      }
    },
  };
}
export * from "./imaging.ts";
export * from "./providers.ts";
