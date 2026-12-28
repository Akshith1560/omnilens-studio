import { z } from "zod";
const obj = z.strictObject,
  id = z.string().regex(/^[a-zA-Z0-9_-]{1,128}$/),
  unit = z.number().min(0).max(1),
  point = z.tuple([unit, unit]),
  vec = z.tuple([z.number(), z.number(), z.number()]),
  color = z.string().regex(/^#[a-fA-F0-9]{6}$/),
  hash = z.string().regex(/^[a-f0-9]{64}$/);
export const LUT = obj({
  id,
  side: z.int().min(2).max(256),
  sha256: hash,
  strength: unit,
});
export const Light = obj({
  kind: z.enum(["point", "spot", "area", "directional"]),
  position: vec,
  color,
  intensity: z.number().nonnegative(),
  radius: z.number().positive(),
});
export const Overlay = obj({
  reference: id,
  opacity: unit,
  pose: point.array(),
  outline: point.array(),
  target: vec.optional(),
  autoShutter: unit,
}).refine((x) => x.pose.length > 0 || x.outline.length >= 2 || !!x.target);
export const Mask = obj({
  combine: z.enum(["add", "subtract", "intersect"]),
  invert: z.boolean(),
  feather: unit,
  shape: z.discriminatedUnion("kind", [
    obj({
      kind: z.literal("brush"),
      path: point.array().min(1),
      radius: unit.positive(),
    }),
    obj({ kind: z.literal("gradient"), from: point, to: point }).refine((x) =>
      x.from.some((n, i) => n !== x.to[i]),
    ),
    obj({ kind: z.literal("radial"), center: point, radius: unit.positive() }),
    obj({ kind: z.literal("bitmap"), asset: id }),
  ]),
});
export const Operation = z.discriminatedUnion("kind", [
  obj({ kind: z.literal("exposure"), ev: z.number().min(-16).max(16) }),
  obj({
    kind: z.literal("adjust"),
    control: z.enum([
      "contrast",
      "shadows",
      "highlights",
      "temperature",
      "saturation",
      "detail",
      "halation",
      "bokeh",
    ]),
    amount: z.number().min(-1).max(1),
  }),
  obj({
    kind: z.literal("curve"),
    points: point
      .array()
      .min(2)
      .refine((p) => p.every(([x], i) => !i || x > p[i - 1]![0])),
  }),
  obj({ kind: z.literal("lut"), lut: LUT }),
  obj({ kind: z.literal("relight"), light: Light }),
]);
const base = {
  id,
  opacity: unit,
  visible: z.boolean(),
  blend: z.enum([
    "normal",
    "screen",
    "multiply",
    "overlay",
    "softLight",
    "difference",
  ]),
  masks: Mask.array(),
  edits: Operation.array(),
};
export const Layer = obj({
  ...base,
  content: z.discriminatedUnion("kind", [
    obj({ kind: z.literal("image"), asset: id }),
    obj({
      kind: z.literal("text"),
      text: z.string().min(1),
      font: id,
      color,
      position: point,
      size: z.number().positive(),
    }),
    obj({ kind: z.literal("adjustment") }),
    obj({
      kind: z.literal("group"),
      get children(): z.ZodArray<typeof Layer> {
        return Layer.array();
      },
    }),
  ]),
});
export const Recipe = obj({
  version: z.literal(1),
  source: id,
  layers: Layer.array(),
  overlay: Overlay.optional(),
}).refine((r) => {
  const seen = new Set<string>();
  function valid(l: z.infer<typeof Layer>): boolean {
    if (seen.has(l.id)) return false;
    seen.add(l.id);
    return l.content.kind !== "group" || l.content.children.every(valid);
  }
  return r.layers.every(valid);
}, "Duplicate layer ID");
export const Preset = obj({
  name: z.string().trim().min(1),
  operations: Operation.array().min(1),
});
export const VoiceAction = z.discriminatedUnion("action", [
  obj({ action: z.enum(["undo", "redo", "capture"]) }),
  obj({ action: z.literal("apply"), layer: id, operation: Operation }),
  obj({ action: z.literal("frame"), overlay: Overlay }),
]);
export const Manifest = obj({
  version: z.literal(1),
  sequence: z.int().positive(),
  issued: z.iso.datetime(),
  packs: obj({
    kind: z.enum([
      "lut",
      "film",
      "shaderPreset",
      "pose",
      "framing",
      "carousel",
      "collage",
      "preset",
    ]),
    url: z.url({ protocol: /^https$/ }),
    sha256: hash,
    bytes: z.int().positive(),
  })
    .array()
    .min(1),
  signature: z.base64().refine((s) => s.length === 88 && s.endsWith("==")),
});
export type Recipe = z.infer<typeof Recipe>;
export type VoiceAction = z.infer<typeof VoiceAction>;
