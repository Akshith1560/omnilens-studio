import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { imaging } from "./index.ts";
for (const k of ["cutout", "depth", "upscale", "lama"] as const)
  test(k + " ONNX", { skip: !process.env.MODELS }, async () => {
    const model = await imaging(
      k,
      await readFile(process.env.MODELS + "/" + k + ".onnx"),
    );
    try {
      const s = model.size,
        n = s * s,
        rgba = new Uint8ClampedArray(4 * n),
        mask = new Uint8Array(n);
      for (let i = 0; i < n; i++) {
        const hit =
          Math.abs((i % s) - s / 2) < 8 &&
          Math.abs(Math.floor(i / s) - s / 2) < 8;
        mask[i] = hit ? 255 : 0;
        rgba.set(
          hit
            ? [0, 0, 0, 255]
            : [80 + Math.round((120 * (i % s)) / s), 160, 190, 255],
          i * 4,
        );
      }
      const result = await model.run(rgba, mask);
      if (k === "lama") {
        assert.deepEqual(result.slice(0, 4), rgba.slice(0, 4));
        const center = result.slice(
          4 * (n / 2 + s / 2),
          4 * (n / 2 + s / 2 + 1),
        );
        console.log("LaMa center", center);
        assert.ok(center[1]! > 70 && center[2]! > 80);
      } else if (k === "upscale") {
        assert.equal(result.length, n * 64);
        assert.ok(result[2]! > 30);
      } else {
        assert.equal(result.length, n);
        assert.ok(result.some((v) => v > 100));
      }
    } finally {
      await model.dispose();
    }
  });
import { select, refocus, comfy, byok } from "./index.ts";
test("point mask and focal plane", () => {
  const m = new Uint8ClampedArray([255, 0, 255]);
  assert.deepEqual(Array.from(select(m, 3, 0, 0)), [255, 0, 0]);
  const p = new Uint8ClampedArray(12);
  p[0] = 255;
  assert.deepEqual(refocus(p, m, 3, 255, 6), p);
});
test("provider contracts", async () => {
  assert.throws(() => comfy({}, "1"));
  const key = await crypto.subtle.generateKey(
    { name: "AES-GCM", length: 256 },
    false,
    ["encrypt", "decrypt"],
  );
  await assert.rejects(byok("http://example.org", "local-test", key));
  const provider = await byok("https://example.org/image", "local-test", key);
  assert.equal(typeof provider.generate, "function");
});
