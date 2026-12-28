import { analyze, match, autoCube, dna, pinURL } from "./index.ts";
import assert from "node:assert/strict";
import test from "node:test";
function box(x: number, color: number) {
  const data = new Uint8ClampedArray(96 * 64 * 4);
  for (let i = 0; i < 96 * 64; i++) {
    const y = Math.floor(i / 96);
    const value =
      i % 96 >= x && i % 96 < x + 24 && y >= 10 && y < 54 ? color : 0;
    data.set([value, value * 0.7, value * 0.4, 255], i * 4);
  }
  return { data, width: 96, height: 64 };
}
test("match and Canny", () => {
  const a = analyze(box(10, 255)),
    b = analyze(box(10, 244)),
    c = analyze(box(62, 255));
  assert.ok(a.n > 90 && a.n < 200);
  console.log("aligned", match(a, b), "misaligned", match(a, c));
  assert.ok(match(a, b).score > 90);
  assert.ok(match(a, c).score < 40);
  assert.equal(match(a, c).cue, "Shift left");
  assert.equal(match(a, analyze(box(0, 0))).score, 0);
});
test("LAB transfer", () => {
  const a = box(3, 120),
    b = box(3, 240);
  assert.ok(dna(b).mean[0]! > dna(a).mean[0]!);
  const lut = autoCube(a, b);
  assert.equal(lut.split("\n").length, 4914);
  assert.doesNotMatch(lut, /NaN|Infinity/);
  assert.notEqual(lut, autoCube(a, a));
});
test("pin boundaries", () => {
  assert.equal(
    pinURL("https://www.pinterest.com/pin/123/").pathname,
    "/pin/123/",
  );
  for (const url of [
    "http://i.pinimg.com/x",
    "https://www.pinterest.com.evil.test/pin/123",
    "https://127.0.0.1/",
  ])
    assert.throws(() => pinURL(url));
});

import { Shutter } from "./index.ts";
test("hold for 600 ms and fire only once until reset", () => {
  const s = new Shutter();
  assert.equal(s.update(95, 100), false);
  assert.equal(s.update(96, 699), false);
  assert.equal(s.update(96, 700), true);
  assert.equal(s.update(99, 800), false);
  assert.equal(s.update(90, 900), false);
  assert.equal(s.update(100, 1000), false);
  assert.equal(s.update(99, 1600), true);
});
