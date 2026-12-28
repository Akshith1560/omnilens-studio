import * as ort from "onnxruntime-web";
import { verified } from "./index.ts";
export const weights = {
  cutout: [
    "BritishWerewolf/U-2-Netp/resolve/main/onnx/model.onnx",
    "309c8469258dda742793dce0ebea8e6dd393174f89934733ecc8b14c76f4ddd8",
    320,
  ],
  depth: [
    "onnx-community/depth-anything-v2-small/resolve/main/onnx/model_quantized.onnx",
    "fcf51f1b230362b28690bb9d1809bf0431f29cad20534e3f589bd7285547f20d",
    518,
  ],
  upscale: [
    "bukuroo/RealESRGAN-ONNX/resolve/main/real-esrgan-x4plus-128.onnx",
    "6a6f4a3d58553d40fdd443d9e5f4b2deb9b52bef1ec2947700fc2167ac876c7d",
    128,
  ],
  lama: [
    "Carve/LaMa-ONNX/resolve/main/lama_fp32.onnx",
    "1faef5301d78db7dda502fe59966957ec4b79dd64e16f03ed96913c7a4eb68d6",
    512,
  ],
} as const;
type Kind = keyof typeof weights;
export async function imaging(kind: Kind, local?: Uint8Array) {
  const [path, hash, size] = weights[kind];
  const bytes = await verified(
    local ??
      new Uint8Array(
        await (await fetch("https://huggingface.co/" + path)).arrayBuffer(),
      ),
    hash,
  );
  ort.env.wasm.numThreads = 1;
  const session = await ort.InferenceSession.create(bytes, {
    executionProviders: ["wasm"],
  });
  return {
    size,
    dispose: () => session.release(),
    async run(rgba: Uint8ClampedArray, mask?: Uint8Array) {
      const n = size * size;
      if (rgba.length !== 4 * n || (kind === "lama" && mask?.length !== n))
        throw RangeError("Incorrect image or mask size");
      const input = new Float32Array(n * 3);
      for (let k = 0; k < 3; k++)
        for (let i = 0; i < n; i++) {
          const c = rgba[i * 4 + k]! / 255;
          input[k * n + i] =
            kind === "cutout" || kind === "depth"
              ? (c - [0.485, 0.456, 0.406][k]!) / [0.229, 0.224, 0.225][k]!
              : c;
        }
      const feeds: Record<string, ort.Tensor> = {};
      for (const name of session.inputNames) {
        const isMask = name.toLowerCase().includes("mask");
        feeds[name] = new ort.Tensor(
          "float32",
          isMask ? Float32Array.from(mask!, (x) => (x > 127 ? 1 : 0)) : input,
          [1, isMask ? 1 : 3, size, size],
        );
      }
      let out: ort.InferenceSession.OnnxValueMapType = {};
      try {
        out = await session.run(feeds);
        const data = out[session.outputNames[0]!]!.data as Float32Array;
        if (!data.every(Number.isFinite))
          throw Error("Invalid inference output");
        if (kind === "cutout" || kind === "depth") {
          let min = Infinity,
            max = -Infinity;
          for (const x of data) {
            min = Math.min(min, x);
            max = Math.max(max, x);
          }
          return new Uint8ClampedArray(
            data.map((x) => (255 * (x - min)) / Math.max(max - min, 1e-8)),
          );
        }
        const count = kind === "upscale" ? 16 * n : n;
        const pixels = new Uint8ClampedArray(count * 4);
        for (let i = 0; i < count; i++) {
          for (let c = 0; c < 3; c++)
            pixels[4 * i + c] =
              kind === "lama" && mask![i]! <= 127
                ? rgba[4 * i + c]!
                : data[c * count + i]! * (kind === "lama" ? 1 : 255);
          pixels[i * 4 + 3] = kind === "lama" ? rgba[i * 4 + 3]! : 255;
        }
        return pixels;
      } finally {
        for (const tensor of [...Object.values(feeds), ...Object.values(out)])
          tensor.dispose();
      }
    },
  };
}

// Keep only the connected component of a model mask selected by the user.
export function select(
  mask: Uint8ClampedArray,
  w: number,
  x: number,
  y: number,
) {
  const h = mask.length / w;
  if (
    !Number.isInteger(h) ||
    !Number.isInteger(x) ||
    !Number.isInteger(y) ||
    x < 0 ||
    y < 0 ||
    x >= w ||
    y >= h
  )
    throw RangeError("Invalid mask or seed");
  const out = new Uint8ClampedArray(mask.length),
    stack = [y * w + x];
  while (stack.length) {
    const i = stack.pop()!;
    if (out[i] || mask[i]! < 128) continue;
    out[i] = mask[i]!;
    if (i % w > 0) stack.push(i - 1);
    if (i % w < w - 1) stack.push(i + 1);
    if (i >= w) stack.push(i - w);
    if (i < mask.length - w) stack.push(i + w);
  }
  return out;
}
export function refocus(
  pixels: Uint8ClampedArray,
  depth: Uint8ClampedArray,
  w: number,
  focus: number,
  aperture: number,
) {
  const h = depth.length / w;
  if (
    !Number.isInteger(h) ||
    pixels.length !== 4 * depth.length ||
    !Number.isFinite(aperture + focus)
  )
    throw RangeError("Invalid depth frame");
  const result = pixels.slice();
  for (let i = 0; i < depth.length; i++) {
    const r = Math.min(
      24,
      Math.round((Math.abs(depth[i]! - focus) * aperture) / 255),
    );
    if (r < 1) continue;
    const x = i % w,
      y = Math.floor(i / w);
    const sum = [0, 0, 0];
    let count = 0;
    for (let t = 0; t < 32; t++) {
      const radius = r * Math.sqrt(t / 32);
      const a = x + Math.round(radius * Math.cos(t * 2.39996)),
        b = y + Math.round(radius * Math.sin(t * 2.39996));
      if (a < 0 || a >= w || b < 0 || b >= h) continue;
      const j = b * w + a;
      if (Math.abs(depth[j]! - depth[i]!) > 40) continue;
      count++;
      for (let k = 0; k < 3; k++) sum[k] = sum[k]! + pixels[4 * j + k]!;
    }
    for (let k = 0; k < 3; k++) result[4 * i + k] = sum[k]! / count;
  }
  return result;
}
