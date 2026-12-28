import { VoiceAction } from "@omnilens/recipe-schema";
export { refocus } from "@omnilens/ai-runtime";
export type Vec = [number, number, number];
const dot = (a: Vec, b: Vec) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
function unit(x: number, y: number, z: number): Vec {
  const r = Math.hypot(x, y, z);
  return r > 1e-7 ? [x / r, y / r, z / r] : [0, 0, 1];
}
export function normals(depth: Uint8ClampedArray, w: number, strength = 4) {
  const h = depth.length / w;
  if (!Number.isInteger(h) || w <= 0 || h <= 0 || !Number.isFinite(strength))
    throw RangeError("Invalid depth map");
  const out = new Float32Array(depth.length * 3);
  for (let i = 0; i < depth.length; i++) {
    const l = i % w === 0 ? i : i - 1,
      r = i % w === w - 1 ? i : i + 1;
    const t = i < w ? i : i - w,
      b = i + w >= depth.length ? i : i + w;
    out.set(
      unit(
        ((depth[l]! - depth[r]!) * strength) / 255,
        ((depth[t]! - depth[b]!) * strength) / 255,
        1,
      ),
      i * 3,
    );
  }
  return out;
}
export function relight(
  pixels: Uint8ClampedArray,
  depth: Uint8ClampedArray,
  w: number,
  light: Vec,
  energy = 1,
  roughness = 0.5,
) {
  if (
    pixels.length !== 4 * depth.length ||
    ![...light, energy, roughness].every(Number.isFinite)
  )
    throw RangeError("Invalid light");
  const ns = normals(depth, w),
    out = pixels.slice(),
    h = depth.length / w;
  const alpha = Math.min(1, Math.max(0.08, roughness)) ** 2,
    k = (alpha + 1) ** 2 / 8;
  const visibility = (v: number) => v / (v * (1 - k) + k);
  for (let i = 0; i < depth.length; i++) {
    const n: Vec = [ns[3 * i]!, ns[3 * i + 1]!, ns[3 * i + 2]!];
    const dx = light[0] - ((i % w) + 0.5) / w,
      dy = light[1] - (Math.floor(i / w) + 0.5) / h,
      dz = light[2] - depth[i]! / 255;
    const l = unit(dx, dy, dz),
      half = unit(l[0], l[1], l[2] + 1);
    const nl = Math.max(0, dot(n, l)),
      nv = Math.max(0, n[2]),
      nh = Math.max(0, dot(n, half));
    const d = alpha ** 2 / (Math.PI * (nh * nh * (alpha ** 2 - 1) + 1) ** 2);
    const f = 0.04 + 0.96 * (1 - Math.max(0, half[2])) ** 5;
    const spec =
      (d * f * visibility(nl) * visibility(nv)) /
      Math.max(0.00001, 4 * nl * nv);
    const incident =
      (nl * Math.max(0, energy)) / (0.3 + dx * dx + dy * dy + dz * dz);
    for (let c = 0; c < 3; c++) {
      const base = (pixels[4 * i + c]! / 255) ** 2.2;
      const value =
        base * 0.32 + incident * ((base * (1 - f)) / Math.PI + spec);
      out[4 * i + c] = 255 * Math.min(1, value) ** (1 / 2.2);
    }
  }
  return out;
}
export function parallax(
  pixels: Uint8ClampedArray,
  depth: Uint8ClampedArray,
  w: number,
  dx: number,
  dy: number,
) {
  const h = depth.length / w;
  if (
    !Number.isInteger(h) ||
    pixels.length !== depth.length * 4 ||
    !Number.isFinite(dx + dy)
  )
    throw Error("Invalid frame");
  const out = pixels.slice();
  for (let i = 0; i < depth.length; i++) {
    const z = depth[i]! / 255 - 0.5;
    const x = Math.max(0, Math.min(w - 1, (i % w) - z * dx)),
      y = Math.max(0, Math.min(h - 1, Math.floor(i / w) - z * dy));
    const a = Math.floor(x),
      b = Math.floor(y),
      u = x - a,
      v = y - b;
    for (let c = 0; c < 4; c++) {
      const row = (j: number) =>
        pixels[4 * (j * w + a) + c]! * (1 - u) +
        pixels[4 * (j * w + Math.min(a + 1, w - 1)) + c]! * u;
      out[i * 4 + c] = row(b) * (1 - v) + row(Math.min(b + 1, h - 1)) * v;
    }
  }
  return out;
}
// Column-major view-projection matrix, WebGPU depth range.
export function project(point: Vec, m: number[], w: number, h: number) {
  if (m.length !== 16 || ![...m, ...point, w, h].every(Number.isFinite))
    throw Error("Invalid transform");
  const coord = (i: number) =>
    m[i]! * point[0] + m[i + 4]! * point[1] + m[i + 8]! * point[2] + m[i + 12]!;
  const d = coord(3);
  if (d <= 1e-6) return null;
  const [x, y, z] = [coord(0) / d, coord(1) / d, coord(2) / d] as Vec;
  if (Math.abs(x) > 1 || Math.abs(y) > 1 || z < 0 || z > 1) return null;
  return { x: ((1 + x) * w) / 2, y: ((1 - y) * h) / 2, z };
}
export function direct(transcript: string, layer: string): VoiceAction {
  const phrase = transcript
    .trim()
    .toLowerCase()
    .replace(/[.!?]$/, "");
  if (["undo", "redo", "capture"].includes(phrase))
    return VoiceAction.parse({ action: phrase });
  const match =
    /^(?:set )?(exposure|contrast|shadows|highlights|saturation|detail|temperature|bokeh|halation) (?:to )?(minus |plus |[+-]?)(\d+(?:\.\d+)?)(?: ev| stops?| percent|%)?$/.exec(
      phrase,
    );
  if (!match) throw Error("Unrecognized command");
  const amount =
    Number(match[3]) * (match[2]?.startsWith("m") || match[2] === "-" ? -1 : 1);
  const operation =
    match[1] === "exposure"
      ? { kind: "exposure", ev: amount }
      : { kind: "adjust", control: match[1], amount: amount / 100 };
  return VoiceAction.parse({ action: "apply", layer, operation });
}
