import { PDFDocument } from "pdf-lib";
export type Brand = {
  name: string;
  colors: string[];
  font: string;
  logo?: string;
};
export function saveBrand(brand: Brand) {
  if (
    !brand.name.trim() ||
    !brand.font.trim() ||
    !brand.colors.length ||
    brand.colors.some((c) => !/^#[0-9a-f]{6}$/i.test(c))
  )
    throw Error("Invalid brand");
  localStorage.setItem("omnilens:brand:" + brand.name, JSON.stringify(brand));
}
export function loadBrand(name: string): Brand | null {
  return JSON.parse(localStorage.getItem("omnilens:brand:" + name) ?? "null");
}
export async function font(family: string, custom?: Blob) {
  if (!/^[\w -]{1,80}$/.test(family)) throw Error("Invalid family");
  if (custom) {
    const face = await new FontFace(family, await custom.arrayBuffer()).load();
    document.fonts.add(face);
  } else {
    const link = document.createElement("link");
    link.rel = "stylesheet";
    link.href =
      "https://fonts.googleapis.com/css2?family=" +
      encodeURIComponent(family) +
      "&display=swap";
    await new Promise<void>((resolve, reject) => {
      link.onload = () => resolve();
      link.onerror = reject;
      document.head.append(link);
    });
    await document.fonts.load('16px "' + family + '"');
  }
}
type Object2D = {
  x: number;
  y: number;
  color: string;
  rotation?: number;
  behind?: boolean;
};
export type Element = Object2D &
  (
    | { kind: "text"; text: string; font: string; size: number }
    | { kind: "path"; d: string; scale: number }
  );
export type Design = { width: number; height: number; elements: Element[] };
function canvas(w: number, h: number) {
  if (!Number.isSafeInteger(w) || !Number.isSafeInteger(h) || w <= 0 || h <= 0)
    throw RangeError("Invalid dimensions");
  const c = document.createElement("canvas");
  c.width = w;
  c.height = h;
  return c;
}
export function snap(value: number, guides: number[], tolerance = 6) {
  if (guides.includes(value)) return value;
  return guides.reduce(
    (best, g) =>
      Math.abs(value - g) <= tolerance &&
      (best === value || Math.abs(value - g) < Math.abs(value - best))
        ? g
        : best,
    value,
  );
}
export function resize(doc: Design, width: number, height: number): Design {
  const scale = Math.min(width / doc.width, height / doc.height);
  return {
    width,
    height,
    elements: doc.elements.map((e) => {
      const xy = {
        x: (e.x * width) / doc.width,
        y: (e.y * height) / doc.height,
      };
      return e.kind === "text"
        ? { ...e, ...xy, size: e.size * scale }
        : { ...e, ...xy, scale: e.scale * scale };
    }),
  };
}
export function draw(
  doc: Design,
  background?: CanvasImageSource,
  subject?: CanvasImageSource,
) {
  const { width: w, height: h } = doc,
    c = canvas(w, h),
    ctx = c.getContext("2d")!;
  if (background) ctx.drawImage(background, 0, 0, w, h);
  const objects = (behind: boolean) => {
    for (const e of doc.elements) {
      if (!!e.behind !== behind) continue;
      ctx.save();
      ctx.translate(e.x, e.y);
      ctx.rotate(e.rotation ?? 0);
      ctx.fillStyle = e.color;
      if (e.kind === "text") {
        ctx.font = e.size + 'px "' + e.font + '"';
        ctx.fillText(e.text, 0, 0);
      } else {
        ctx.scale(e.scale, e.scale);
        ctx.fill(new Path2D(e.d));
      }
      ctx.restore();
    }
  };
  objects(true);
  if (subject) ctx.drawImage(subject, 0, 0, w, h);
  objects(false);
  return c;
}
export function slices(image: HTMLCanvasElement, count: number) {
  if (!Number.isSafeInteger(count) || count < 1 || count > image.width)
    throw RangeError("Invalid slide count");
  return Array.from({ length: count }, (_, i) => {
    const x = Math.floor((i * image.width) / count),
      end = Math.floor(((i + 1) * image.width) / count);
    const part = canvas(end - x, image.height);
    part.getContext("2d")!.drawImage(image, -x, 0);
    return part;
  });
}
export async function encode(
  image: HTMLCanvasElement,
  type: "png" | "jpeg" | "webp",
  quality = 0.95,
) {
  return new Promise<Blob>((resolve, reject) =>
    image.toBlob(
      (blob) =>
        blob?.type === "image/" + type
          ? resolve(blob)
          : reject(Error("Encoder unavailable")),
      "image/" + type,
      quality,
    ),
  );
}
export async function pdf(slides: HTMLCanvasElement[]) {
  const file = await PDFDocument.create();
  for (const slide of slides) {
    const asset = await file.embedPng(
      await (await encode(slide, "png")).arrayBuffer(),
    );
    file.addPage([slide.width, slide.height]).drawImage(asset);
  }
  return new Blob([new Uint8Array(await file.save())], {
    type: "application/pdf",
  });
}
