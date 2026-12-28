import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { landmarks, verified } from "./index.ts";
test("reject changed model", async () => {
  await assert.rejects(verified(new Uint8Array(100), "wrong"));
});
for (const k of ["pose", "mesh"] as const)
  test(k + " local inference", { skip: !process.env.MODELS }, async () => {
    const model = await landmarks(
      k,
      await readFile(process.env.MODELS + "/" + k + ".onnx"),
    );
    try {
      const r = await model.infer(new Float32Array(256 * 256 * 3));
      assert.equal(r.points.length, k === "pose" ? 33 : 478);
      assert.ok(
        r.points.every((p) => Number.isFinite(p.x + p.y + p.visibility)),
      );
      assert.ok(r.confidence < 0.5);
    } finally {
      await model.dispose();
    }
  });
