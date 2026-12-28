import { test } from "node:test";
import assert from "node:assert/strict";
import type { ZodType } from "zod";
import * as s from "./index.ts";
function check(name: string, schema: ZodType, value: object, ...bad: object[]) {
  test(name, () => {
    assert.deepEqual(schema.parse(JSON.parse(JSON.stringify(value))), value);
    for (const patch of [...bad, { unknown: true }])
      assert.equal(
        schema.safeParse({ ...value, ...patch }).success,
        false,
        JSON.stringify(patch),
      );
  });
}
const sha256 = "a".repeat(64),
  lut = { id: "a", side: 33, sha256, strength: 1 },
  light = {
    kind: "area",
    position: [0, 0, 1],
    radius: 1,
    intensity: 1,
    color: "#ff0000",
  };
check(
  "cube",
  s.LUT,
  lut,
  { side: 1 },
  { side: 257 },
  { sha256: "" },
  { strength: 1.1 },
);
check(
  "lighting",
  s.Light,
  light,
  { position: [0, 1] },
  { intensity: -1 },
  { radius: 0 },
  { color: "red" },
);
const overlay = {
  reference: "a",
  opacity: 0.4,
  pose: [[0, 1]],
  outline: [],
  autoShutter: 0.95,
};
check(
  "framing",
  s.Overlay,
  overlay,
  { pose: [] },
  { pose: [[0, 2]] },
  { autoShutter: 95 },
);
const masks = [
  { kind: "brush", path: [[0, 0]], radius: 1 },
  { kind: "gradient", from: [0, 0], to: [1, 1] },
  { kind: "radial", center: [0, 0], radius: 1 },
  { kind: "bitmap", asset: "a" },
].map((shape) => ({ combine: "add", invert: false, feather: 0, shape }));
for (const m of masks)
  check(
    m.shape.kind,
    s.Mask,
    m,
    { combine: "bad" },
    { shape: { ...m.shape, radius: 0 } },
    { feather: -1 },
  );
const edits = [
  { kind: "exposure", ev: 1 },
  { kind: "relight", light },
  { kind: "lut", lut },
  { kind: "adjust", control: "detail", amount: 1 },
  {
    kind: "curve",
    points: [
      [0, 0],
      [1, 1],
    ],
  },
];
check(
  "preset",
  s.Preset,
  { name: "Film", operations: edits },
  { operations: [] },
  {
    operations: [
      {
        kind: "curve",
        points: [
          [1, 0],
          [0, 1],
        ],
      },
    ],
  },
);
const image = {
  id: "i",
  visible: true,
  opacity: 1,
  blend: "normal",
  content: { kind: "image", asset: "a" },
  masks,
  edits,
};
const group = {
  ...image,
  id: "g",
  content: { kind: "group", children: [image] },
};
check(
  "layer",
  s.Layer,
  image,
  { blend: "x" },
  { opacity: -1 },
  { edits: [{ kind: "exposure", ev: Infinity }] },
);
check(
  "recursive recipe",
  s.Recipe,
  { version: 1, source: "a", overlay, layers: [group] },
  { layers: [group, image] },
  { version: 2 },
  { source: "../file" },
);
check(
  "voice edits",
  s.VoiceAction,
  { action: "apply", layer: "i", operation: edits[0] },
  { operation: null },
  { action: "capture" },
);
for (const action of ["undo", "redo", "capture"])
  check(action, s.VoiceAction, { action }, { action: "execute" });
check(
  "voice guide",
  s.VoiceAction,
  { action: "frame", overlay },
  { overlay: null },
);
const pack = { kind: "film", url: "https://example.org/a", bytes: 123, sha256 };
check(
  "OTA envelope",
  s.Manifest,
  {
    version: 1,
    sequence: 1,
    issued: "2026-01-01T00:00:00Z",
    signature: Buffer.alloc(64).toString("base64"),
    packs: [pack],
  },
  { signature: "a" },
  { packs: [] },
  { packs: [{ ...pack, url: "http://example.org" }] },
  { sequence: 0 },
  { packs: [{ ...pack, kind: "script" }] },
);
