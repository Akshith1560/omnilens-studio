import type { Point } from "@omnilens/ai-runtime";
export type Frame = { width: number; height: number; data: Uint8ClampedArray };
export function canny(
  { data, width: w, height: h }: Frame,
  low = 35,
  high = 90,
) {
  const n = w * h;
  if (data.length !== 4 * n || w < 5 || h < 5 || low <= 0 || high < low)
    throw RangeError("Invalid frame or thresholds");
  const y = new Float32Array(n),
    g = y.slice(),
    m = y.slice(),
    dir = new Int32Array(n);
  for (let i = 0; i < n; i++)
    y[i] =
      0.299 * data[i * 4]! +
      0.587 * data[i * 4 + 1]! +
      0.114 * data[i * 4 + 2]!;
  const each = (pad: number, fn: (i: number) => void) => {
    for (let j = pad; j < h - pad; j++)
      for (let k = pad; k < w - pad; k++) fn(j * w + k);
  };
  each(1, (i) => {
    let sum = 0;
    for (let a = -1; a <= 1; a++)
      for (let b = -1; b <= 1; b++)
        sum += (a ? 1 : 2) * (b ? 1 : 2) * y[i + a * w + b]!;
    g[i] = sum / 16;
  });
  each(2, (i) => {
    const d = (a: number, b: number) =>
      g[i + a - b]! +
      2 * g[i + a]! +
      g[i + a + b]! -
      g[i - a - b]! -
      2 * g[i - a]! -
      g[i - a + b]!;
    const x = d(1, w),
      v = d(w, 1);
    m[i] = Math.hypot(x, v);
    dir[i] = [1, w + 1, w, w - 1][
      (Math.round((Math.atan2(v, x) * 4) / Math.PI) + 4) % 4
    ]!;
  });
  const edge = new Uint8Array(n),
    stack: number[] = [];
  each(2, (i) => {
    const s = dir[i]!,
      v = m[i]!;
    if (v >= low && v > m[i - s]! && v >= m[i + s]!) {
      edge[i] = 1;
      if (v >= high) stack.push(i);
    }
  });
  while (stack.length) {
    const i = stack.pop()!;
    if (edge[i] === 255) continue;
    edge[i] = 255;
    for (const d of [-1, 1, w, -w, w - 1, w + 1, 1 - w, -1 - w])
      if (edge[i + d] === 1) stack.push(i + d);
  }
  return edge.map((v) => (v === 255 ? 255 : 0));
}
export function analyze(
  frame: Frame,
  points: Point[] = [],
  pitch = 0,
  roll = 0,
) {
  const edges = canny(frame);
  let x = 0,
    y = 0,
    n = 0,
    lum = 0,
    direction = 0;
  edges.forEach((v, i) => {
    const u = (i % frame.width) / frame.width;
    if (v) {
      x += u;
      y += Math.floor(i / frame.width) / frame.height;
      n++;
    }
    const l =
      (frame.data[4 * i]! + frame.data[4 * i + 1]! + frame.data[4 * i + 2]!) /
      765;
    lum += l;
    direction += l * (u - 0.5);
  });
  return {
    edges,
    width: frame.width,
    x: x / (n || 1),
    y: y / (n || 1),
    n,
    points,
    pitch,
    roll,
    lum: lum / edges.length,
    direction: direction / (lum || 1),
  };
}
type Analysis = ReturnType<typeof analyze>;
export function match(ref: Analysis, live: Analysis) {
  if (ref.edges.length !== live.edges.length || ref.width !== live.width)
    throw Error("Resize to common dimensions");
  if (!ref.n || !live.n) return { score: 0, cue: "Find a visible subject" };
  let common = 0;
  ref.edges.forEach((v, i) => {
    if (v && live.edges[i]) common++;
  });
  let pose = common / (ref.n + live.n - common);
  let dot = 0,
    a = 0,
    b = 0;
  ref.points.forEach((p, i) => {
    const q = live.points[i];
    if (!q || Math.min(p.visibility, q.visibility) < 0.5) return;
    const x = p.x - ref.x,
      y = p.y - ref.y,
      u = q.x - live.x,
      v = q.y - live.y;
    dot += x * u + y * v;
    a += x * x + y * y;
    b += u * u + v * v;
  });
  if (a * b > 0) pose = (pose + Math.max(0, dot / Math.sqrt(a * b))) / 2;
  const dx = live.x - ref.x,
    dy = live.y - ref.y,
    tilt = ref.pitch - live.pitch;
  const scale = Math.sqrt(live.n / ref.n);
  const position = Math.max(
    0,
    1 - 4 * Math.hypot(dx, dy) - Math.abs(Math.log(scale)),
  );
  const angle = Math.max(
    0,
    1 - (Math.abs(tilt) + Math.abs(live.roll - ref.roll)) / 30,
  );
  const light = Math.max(
    0,
    1 -
      Math.abs(live.lum - ref.lum) * 2 -
      Math.abs(live.direction - ref.direction) * 3,
  );
  const score = Math.min(
    100,
    Math.round(40 * pose + 25 * position + 20 * angle + 15 * light),
  );
  const cue =
    score >= 95
      ? "Hold steady"
      : Math.abs(tilt) > 3
        ? "Tilt " +
          (tilt > 0 ? "up " : "down ") +
          Math.round(Math.abs(tilt)) +
          "°"
        : Math.abs(dx) > 0.05
          ? dx > 0
            ? "Shift left"
            : "Shift right"
          : Math.abs(dy) > 0.05
            ? dy > 0
              ? "Raise subject"
              : "Lower subject"
            : scale > 1.1
              ? "Move back"
              : scale < 0.9
                ? "Move closer"
                : light < 0.7
                  ? "Match lighting"
                  : "Align outline";
  return { score, cue };
}
const links = [
  [0, 1, 2, 3, 7],
  [0, 4, 5, 6, 8],
  [9, 10],
  [11, 12, 24, 23, 11],
  [11, 13, 15, 17, 19, 15, 21],
  [12, 14, 16, 18, 20, 16, 22],
  [23, 25, 27, 29, 31, 27],
  [24, 26, 28, 30, 32, 28],
];
export function overlay(
  ctx: CanvasRenderingContext2D,
  points: Point[],
  face = false,
) {
  const { width: w, height: h } = ctx.canvas;
  ctx.save();
  ctx.fillStyle = ctx.strokeStyle = "#38bdf8";
  ctx.lineWidth = 2;
  for (const p of points)
    if (p.visibility >= 0.5) {
      ctx.beginPath();
      ctx.arc(p.x * w, p.y * h, face ? 1 : 3, 0, 2 * Math.PI);
      ctx.fill();
    }
  if (!face)
    for (const path of links) {
      ctx.beginPath();
      let prev = false;
      for (const i of path) {
        const p = points[i];
        if (!p || p.visibility < 0.5) {
          prev = false;
          continue;
        }
        if (prev) ctx.lineTo(p.x * w, p.y * h);
        else ctx.moveTo(p.x * w, p.y * h);
        prev = true;
      }
      ctx.stroke();
    }
  ctx.restore();
}
export function pinURL(input: string) {
  const url = new URL(input);
  if (
    url.protocol !== "https:" ||
    url.username ||
    url.password ||
    url.port ||
    !(
      url.hostname === "i.pinimg.com" ||
      (/^(www\.)?pinterest\.com$/.test(url.hostname) &&
        /^\/pin\/\d+\/?$/.test(url.pathname))
    )
  )
    throw Error("Use a public Pinterest pin or i.pinimg.com image");
  return url;
}
export async function gallery(
  input: Blob | string,
  load: typeof fetch = fetch,
) {
  if (typeof input !== "string") return createImageBitmap(input);
  let url = pinURL(input);
  if (url.hostname !== "i.pinimg.com") {
    const page = await load(url, { credentials: "omit", redirect: "error" });
    if (!page.ok) throw Error("Pin unavailable. Import the saved image.");
    const meta = new DOMParser()
      .parseFromString(await page.text(), "text/html")
      .querySelector<HTMLMetaElement>('meta[property="og:image"]');
    url = pinURL(meta?.content ?? "");
  }
  if (url.hostname !== "i.pinimg.com") throw Error("No public pin image");
  const res = await load(url, { credentials: "omit", redirect: "error" });
  if (!res.ok || !res.headers.get("content-type")?.startsWith("image/"))
    throw Error("Image unavailable");
  return createImageBitmap(await res.blob());
}
export * from "./color.ts";

export class Shutter {
  private since: number | undefined;
  private fired = false;
  update(score: number, timeMs: number) {
    if (score < 95 || !Number.isFinite(score)) {
      this.since = undefined;
      this.fired = false;
      return false;
    }
    this.since ??= timeMs;
    if (this.fired || timeMs - this.since < 600) return false;
    this.fired = true;
    return true;
  }
}
