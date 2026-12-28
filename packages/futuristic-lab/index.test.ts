import { test } from "node:test";
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync } from "node:fs";
import { tmpdir } from "node:os";
import { direct, normals, relight, project, parallax } from "./index.ts";
import { movie } from "./local.ts";
const d = Uint8ClampedArray.from({ length: 64 * 48 }, (_, i) => (i % 64) * 4),
  p = Uint8ClampedArray.from({ length: d.length * 4 }, (_, i) =>
    i % 4 === 3 ? 255 : i % 256,
  );
test("GGX stability and light movement", () => {
  const ns = normals(d, 64);
  for (let i = 0; i < ns.length; i += 3)
    assert.ok(Math.abs(Math.hypot(ns[i]!, ns[i + 1]!, ns[i + 2]!) - 1) < 1e-5);
  assert.notDeepEqual(
    relight(p, d, 64, [0, 0, 1], 1, 0),
    relight(p, d, 64, [1, 1, 2]),
  );
  assert.throws(() => relight(p, d, 64, [NaN, 0, 1]));
});
test("projection", () => {
  const matrix = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1];
  assert.deepEqual(project([0, 0, 0.5], matrix, 64, 48), {
    x: 32,
    y: 24,
    z: 0.5,
  });
  assert.equal(project([0, 0, -1], matrix, 64, 48), null);
});
test("command AST", () => {
  assert.deepEqual(
    direct("Exposure minus 2 stops.", "img"),
    direct("set exposure to -2", "img"),
  );
  assert.throws(() => direct("contrast 200%", "img"));
  assert.deepEqual(direct("undo", "img"), { action: "undo" });
});
test("parallax and MP4", async () => {
  assert.deepEqual(parallax(p, d, 64, 0, 0), p);
  assert.notDeepEqual(parallax(p, d, 64, 8, 4), p);
  const file = mkdtempSync(tmpdir() + "/omni-") + "/test.mp4";
  await movie(file, p, d, 64, 12);
  assert.equal(
    execFileSync("ffprobe", [
      "-v",
      "error",
      "-count_frames",
      "-show_entries",
      "stream=nb_read_frames",
      "-of",
      "csv=p=0",
      file,
    ])
      .toString()
      .trim(),
    "12",
  );
});
