import test from "node:test";
import assert from "node:assert/strict";
import { chromium } from "playwright";
import { build } from "esbuild";
import { PDFDocument } from "pdf-lib";
import { snap, resize } from "./index.ts";
declare const design: typeof import("./index.ts");
test("snapping and aspect adaptation", () => {
  assert.equal(snap(48, [25, 50, 75]), 50);
  assert.equal(snap(50, [50, 51]), 50);
  assert.equal(
    resize(
      {
        width: 10,
        height: 20,
        elements: [
          {
            kind: "text",
            text: "a",
            x: 5,
            y: 10,
            size: 5,
            color: "#fff",
            font: "Arial",
          },
        ],
      },
      20,
      10,
    ).elements[0]!.x,
    10,
  );
});
test("Chromium export and exact slide reconstruction", async () => {
  const bundle = await build({
    entryPoints: ["index.ts"],
    bundle: true,
    write: false,
    globalName: "design",
    format: "iife",
  });
  const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM ?? "/usr/bin/chromium",
    headless: true,
    args: ["--no-sandbox"],
  });
  try {
    const page = await browser.newPage();
    await page.addScriptTag({ content: bundle.outputFiles[0]!.text });
    const r = await page.evaluate(async () => {
      const foreground = document.createElement("canvas");
      foreground.width = 301;
      foreground.height = 80;
      const ctx = foreground.getContext("2d")!;
      ctx.fillStyle = "#00ff00";
      ctx.fillRect(25, 0, 35, 80);
      const c = design.draw(
        {
          width: 301,
          height: 80,
          elements: [
            {
              kind: "path",
              x: 0,
              y: 0,
              d: "M0 0H301V80H0Z",
              scale: 1,
              color: "#ff0000",
              behind: true,
            },
            {
              kind: "text",
              text: "OMNILENS",
              font: "Arial",
              size: 40,
              color: "#ffffff",
              x: 10,
              y: 50,
              behind: true,
            },
          ],
        },
        undefined,
        foreground,
      );
      const slides = design.slices(c, 3),
        copy = document.createElement("canvas");
      copy.width = c.width;
      copy.height = c.height;
      const o = copy.getContext("2d")!;
      let x = 0;
      for (const part of slides) {
        o.drawImage(part, x, 0);
        x += part.width;
      }
      const bytes = c.getContext("2d")!.getImageData(0, 0, 301, 80).data;
      const actual = o.getImageData(0, 0, 301, 80).data;
      const formats = [];
      for (const f of ["png", "jpeg", "webp"] as const) {
        const image = await createImageBitmap(await design.encode(c, f));
        o.drawImage(image, 0, 0);
        const first = o.getImageData(0, 0, 1, 1).data;
        formats.push(image.width === 301 && first[0]! > 245 && first[1]! < 10);
        image.close();
      }
      return {
        exact: bytes.every((v, i) => v === actual[i]),
        text: bytes.some((v, i) => i % 4 === 2 && v > 220),
        subject: bytes[(35 * 301 + 40) * 4 + 1],
        formats,
        pdf: Array.from(
          new Uint8Array(await (await design.pdf(slides)).arrayBuffer()),
        ),
      };
    });
    assert.ok(
      r.exact && r.text && r.subject === 255 && r.formats.every(Boolean),
    );
    assert.deepEqual(
      (await PDFDocument.load(new Uint8Array(r.pdf)))
        .getPages()
        .map((p) => p.getWidth()),
      [100, 100, 101],
    );
  } finally {
    await browser.close();
  }
});
