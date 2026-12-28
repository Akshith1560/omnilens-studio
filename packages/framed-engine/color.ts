import type { Frame } from "./index.ts";
type RGB = [number, number, number];
function lab(r: number, g: number, b: number): RGB {
  const linear = (v: number) =>
    v > 0.04045 ? ((v + 0.055) / 1.055) ** 2.4 : v / 12.92;
  r = linear(r);
  g = linear(g);
  b = linear(b);
  const f = (x: number) => (x > 0.008856 ? Math.cbrt(x) : 7.787 * x + 16 / 116);
  const x = f((0.412456 * r + 0.357576 * g + 0.180438 * b) / 0.95047),
    y = f(0.212673 * r + 0.715152 * g + 0.072175 * b),
    z = f((0.019334 * r + 0.119192 * g + 0.950304 * b) / 1.08883);
  return [116 * y - 16, 500 * (x - y), 200 * (y - z)];
}
function rgb([l, a, b]: RGB) {
  const f = (x: number) => (x > 6 / 29 ? x ** 3 : (x - 16 / 116) / 7.787);
  const v = (l + 16) / 116,
    x = 0.95047 * f(v + a / 500),
    y = f(v),
    z = 1.08883 * f(v - b / 200);
  return [
    3.240454 * x - 1.537139 * y - 0.498531 * z,
    -0.969266 * x + 1.876011 * y + 0.041556 * z,
    0.055643 * x - 0.204026 * y + 1.057225 * z,
  ].map((t) =>
    Math.min(
      1,
      Math.max(0, t > 0.0031308 ? 1.055 * t ** (1 / 2.4) - 0.055 : t * 12.92),
    ),
  );
}
export function dna({ data }: Frame) {
  const mean = [0, 0, 0],
    m2 = [0, 0, 0],
    histogram = new Uint32Array(101);
  let n = 0;
  for (let i = 0; i < data.length; i += 4) {
    if (!data[i + 3]) continue;
    const values = lab(data[i]! / 255, data[i + 1]! / 255, data[i + 2]! / 255);
    n++;
    const bin = Math.round(values[0]);
    histogram[bin] = histogram[bin]! + 1;
    values.forEach((x, k) => {
      const d = x - mean[k]!;
      mean[k] = mean[k]! + d / n;
      m2[k] = m2[k]! + d * (x - mean[k]!);
    });
  }
  if (!n) throw Error("Empty reference");
  return { mean, sd: m2.map((x) => Math.sqrt(x / n)), histogram };
}
export function autoCube(from: Frame, to: Frame, n = 17) {
  if (![17, 33, 65].includes(n)) throw RangeError("Unsupported LUT size");
  const src = dna(from),
    dst = dna(to),
    rows = ["LUT_3D_SIZE " + n];
  for (let b = 0; b < n; b++)
    for (let g = 0; g < n; g++)
      for (let r = 0; r < n; r++) {
        const v = lab(r / (n - 1), g / (n - 1), b / (n - 1));
        const out = v.map(
          (x, i) =>
            dst.mean[i]! +
            (x - src.mean[i]!) * ((dst.sd[i]! + 1) / (src.sd[i]! + 1)),
        ) as RGB;
        rows.push(
          rgb(out)
            .map((x) => x.toFixed(6))
            .join(" "),
        );
      }
  return rows.join("\n");
}
