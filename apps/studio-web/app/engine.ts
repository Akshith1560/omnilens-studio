import { imaging } from "@omnilens/ai-runtime";
import { relight, parallax, refocus } from "@omnilens/futuristic-lab";
import { draw } from "@omnilens/design-engine";
import { autoCube } from "@omnilens/framed-engine";
import { env } from "onnxruntime-web";
export const neutral = {
  exposure: 0,
  saturation: 100,
  contrast: 100,
  detail: 0,
  title: "",
  lift: 0,
  light: 0,
  angle: 35,
  blur: 0,
  shift: 0,
  cut: false,
  behind: true,
  match: 0,
};
export type Edit = typeof neutral;
export type Picture = {
  w: number;
  h: number;
  linear: Float32Array;
  name: string;
  original: File;
  depth?: Uint8ClampedArray;
  mask?: Uint8ClampedArray;
};
const load = (path: string) => import(/* webpackIgnore: true */ path);
async function init() {
  const core = await load("/engine/core_engine.js");
  await core.default();
  const gpu = await load("/engine/render.mjs");
  const adapter = await (
    navigator as Navigator & {
      gpu?: {
        requestAdapter(): Promise<{ requestDevice(): Promise<unknown> }>;
      };
    }
  ).gpu?.requestAdapter();
  if (!adapter)
    throw Error(
      "WebGPU unavailable. Use a WebGPU-enabled browser on HTTPS or localhost.",
    );
  env.wasm.wasmPaths = location.origin + "/engine/";
  return { core, gpu, device: await adapter.requestDevice() };
}
let runtime: ReturnType<typeof init> | undefined;
export function canvas(w: number, h: number) {
  const c = document.createElement("canvas");
  c.width = w;
  c.height = h;
  return c;
}
export async function openImage(file: File): Promise<Picture> {
  if (/\.(dng|nef|cr2|arw)$/i.test(file.name)) {
    const { core } = await (runtime ??= init());
    const f: Float32Array = core.raw_frame(
      new Uint8Array(await file.arrayBuffer()),
    );
    return {
      w: f[0],
      h: f[1],
      linear: f.subarray(2),
      name: file.name,
      original: file,
    };
  }
  const bitmap = await createImageBitmap(file);
  const scale = Math.min(1, 2600 / Math.max(bitmap.width, bitmap.height));
  const w = Math.max(1, Math.round(bitmap.width * scale)),
    h = Math.max(1, Math.round(bitmap.height * scale));
  const ctx = canvas(w, h).getContext("2d")!;
  ctx.drawImage(bitmap, 0, 0, w, h);
  bitmap.close();
  const data = ctx.getImageData(0, 0, w, h).data,
    linear = new Float32Array(data.length);
  const t = Array.from({ length: 256 }, (_, i) =>
    i <= 10 ? i / 3294.6 : ((i / 255 + 0.055) / 1.055) ** 2.4,
  );
  for (let i = 0; i < data.length; i += 4) {
    const r = t[data[i]],
      g = t[data[i + 1]],
      b = t[data[i + 2]];
    linear[i] = 0.6131 * r + 0.3395 * g + 0.0474 * b;
    linear[i + 1] = 0.0702 * r + 0.9164 * g + 0.0134 * b;
    linear[i + 2] = 0.0206 * r + 0.1096 * g + 0.8698 * b;
    linear[i + 3] = data[i + 3] / 255;
  }
  return { w, h, linear, name: file.name, original: file };
}
export function asImage(data: Uint8ClampedArray, w: number, h: number) {
  const c = canvas(w, h),
    ctx = c.getContext("2d")!,
    im = ctx.createImageData(w, h);
  im.data.set(data);
  ctx.putImageData(im, 0, 0);
  return c;
}
async function predict(kind: "depth" | "cutout", src: HTMLCanvasElement) {
  const net = await imaging(kind);
  try {
    const { size } = net,
      ctx = canvas(size, size).getContext("2d")!;
    ctx.drawImage(src, 0, 0, size, size);
    const plane = await net.run(ctx.getImageData(0, 0, size, size).data);
    const img = ctx.createImageData(size, size);
    for (let i = 0; i < plane.length; i++) img.data[i * 4 + 3] = plane[i];
    ctx.putImageData(img, 0, 0);
    const dest = canvas(src.width, src.height).getContext("2d")!;
    dest.drawImage(ctx.canvas, 0, 0, src.width, src.height);
    return dest
      .getImageData(0, 0, src.width, src.height)
      .data.filter((_, i) => i % 4 === 3);
  } finally {
    await net.dispose();
  }
}
const identity =
  "LUT_3D_SIZE 2\n0 0 0\n1 0 0\n0 1 0\n1 1 0\n0 0 1\n1 0 1\n0 1 1\n1 1 1";
export async function develop(pic: Picture, e: Edit, reference?: ImageData) {
  const { gpu, core, device } = await (runtime ??= init());
  const { w, h } = pic;
  const profile = core.default_profile();
  if (e.lift) {
    const spline = core.spline(
      new Float32Array([0, 0, 0.5, 0.5 + e.lift / 200, 1, 1]),
    );
    for (let i = 0; i <= 256; i++) profile[i * 4 + 3] = spline[i];
  }
  const options = {
    pixels: pic.linear,
    width: w,
    height: h,
    cube: identity,
    tone: [e.exposure, e.contrast / 100, 1, e.saturation / 100],
    optics: [e.detail / 100, 0, 0, 0],
    profile,
  };
  let rgba: Uint8ClampedArray = await gpu.render(core, device, options);
  if (reference && e.match) {
    const src = new ImageData(new Uint8ClampedArray(rgba), w, h);
    rgba = await gpu.render(core, device, {
      ...options,
      cube: autoCube(src, reference),
      mix: e.match / 100,
    });
  }
  if (e.light || e.blur || e.shift) {
    pic.depth ??= await predict("depth", asImage(rgba, w, h));
    if (e.light)
      rgba = relight(
        rgba,
        pic.depth,
        w,
        [e.angle / 100, 0.3, 1.3],
        e.light / 25,
      );
    if (e.blur) rgba = refocus(rgba, pic.depth, w, 200, e.blur);
    if (e.shift) rgba = parallax(rgba, pic.depth, w, e.shift, 0);
  }
  const base = asImage(rgba, w, h);
  if (!e.cut && !e.title) return base;
  const size = Math.round(w / Math.max(6, e.title.length * 0.7));
  const text = draw({
    width: w,
    height: h,
    elements: e.title
      ? [
          {
            kind: "text",
            text: e.title,
            font: "Arial",
            size,
            x: w * 0.055,
            y: h * 0.57,
            color: "#ffffff",
          },
        ]
      : [],
  });
  const type = text.getContext("2d")!.getImageData(0, 0, w, h).data;
  const full = new Float32Array(w * h).fill(1);
  const layers = [];
  if (e.title && e.behind) layers.push({ rgba: type, coverage: full });
  if (e.cut) {
    pic.mask ??= await predict("cutout", base);
    layers.push({
      rgba,
      coverage: Float32Array.from(pic.mask, (x) => x / 255),
    });
  }
  if (e.title && !e.behind) layers.push({ rgba: type, coverage: full });
  const pixels = await gpu.composite(
    core,
    device,
    w,
    h,
    e.cut ? new Uint8Array(rgba.length) : rgba,
    layers,
  );
  return asImage(pixels, w, h);
}
export async function project(value?: { file: File; edit: Edit }) {
  const req = indexedDB.open("omnilens", 1);
  req.onupgradeneeded = () => req.result.createObjectStore("projects");
  return new Promise<{ file: File; edit: Edit } | undefined>(
    (resolve, reject) => {
      req.onerror = () => reject(req.error);
      req.onsuccess = () => {
        const db = req.result,
          tx = db.transaction("projects", value ? "readwrite" : "readonly"),
          store = tx.objectStore("projects");
        const op = value ? store.put(value, "latest") : store.get("latest");
        tx.oncomplete = () => {
          db.close();
          resolve(value ?? op.result);
        };
        tx.onabort = () => {
          db.close();
          reject(tx.error);
        };
      };
    },
  );
}
