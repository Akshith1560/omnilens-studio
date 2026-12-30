import { chromium } from "playwright";
import { spawn } from "node:child_process";
import { test } from "node:test";
import assert from "node:assert/strict";
import path from "node:path";
import { setTimeout as pause } from "node:timers/promises";
test(
  "RAW > WebGPU > depth > cutout > type > PNG",
  { timeout: 240000 },
  async (t) => {
    const base = "http://127.0.0.1:3927";
    const server = spawn(
      process.execPath,
      [
        "node_modules/next/dist/bin/next",
        "start",
        "--hostname",
        "127.0.0.1",
        "--port",
        "3927",
      ],
      { env: { ...process.env, NEXT_TELEMETRY_DISABLED: "1" } },
    );
    server.stderr.on("data", (chunk) =>
      console.log(chunk.toString().slice(0, 250)),
    );
    t.after(() => server.kill());
    for (let i = 0; i < 100; i++) {
      try {
        if ((await fetch(base)).ok) break;
      } catch {}
      await pause(250);
    }
    const browser = await chromium.launch({
      executablePath: process.env.CHROMIUM ?? "/usr/bin/chromium",
      args: [
        "--no-sandbox",
        "--enable-unsafe-webgpu",
        "--use-angle=swiftshader",
      ],
    });
    t.after(() => browser.close());
    const page = await browser.newPage();
    const errors = [];
    page.on("pageerror", (e) => {
      console.error(e.message.slice(0, 220));
      errors.push(e.message);
    });
    page.on("console", (m) => {
      if (m.type() === "error") {
        errors.push(m.text());
        console.error(m.text().slice(0, 220));
      }
    });
    page.on("requestfailed", (r) =>
      console.log("Failed", r.url().slice(0, 130)),
    );
    if (process.env.MODELS)
      await page.route("https://huggingface.co/**", (r) =>
        r.fulfill({
          path: path.join(
            process.env.MODELS,
            r.request().url().includes("depth-anything")
              ? "depth.onnx"
              : "cutout.onnx",
          ),
          contentType: "application/octet-stream",
          headers: { "Access-Control-Allow-Origin": "*" },
        }),
      );
    await page.goto(base);
    await page.waitForTimeout(900);
    const status = page.getByRole("status");
    const ready = async () => {
      await page.waitForTimeout(350);
      await page.waitForFunction(
        () =>
          !["Processing…", "Rendering…"].includes(
            document.querySelector('[role="status"]').textContent,
          ),
        undefined,
        { timeout: 90000 },
      );
      assert.equal(await status.textContent(), "Ready");
    };
    const click = async (name) =>
      page.getByRole("button", { name, exact: true }).click();
    const sample = () =>
      page
        .locator("canvas")
        .evaluate((c) =>
          Array.from(
            c.getContext("2d").getImageData(0, 0, c.width, c.height).data,
          ),
        );
    await page
      .getByLabel("Photo files")
      .setInputFiles("../../packages/core-engine/tests/neutral.dng");
    await ready();
    assert.equal(await page.locator("canvas").evaluate((c) => c.width), 64);
    const initial = await sample();
    await click("Thirds");
    assert.equal(await page.locator(".stage").getAttribute("data-guides"), "true");
    assert.deepEqual(await sample(), initial);
    await click("Thirds");
    assert.equal(await page.locator(".stage").getAttribute("data-guides"), "false");
    await page
      .getByRole("slider", { name: "Exposure", exact: true })
      .press("ArrowRight");
    await ready();
    assert.notDeepEqual(await sample(), initial);
    console.log("RAW and WebGPU exposure passed");
    await click("Depth");
    await page.getByLabel("Light intensity").press("ArrowRight");
    await ready();
    assert.notDeepEqual(await sample(), initial);
    console.log("Local depth passed");
    await click("Design");
    await page.getByLabel("AI cutout").check();
    await ready();
    const cut = await sample();
    await page.getByPlaceholder("Add a title").fill("PHOTO");
    await ready();
    assert.notDeepEqual(await sample(), cut);
    assert.ok(await page.getByLabel("Text behind subject").isChecked());
    const [download] = await Promise.all([
      page.waitForEvent("download"),
      click("Export ↗"),
    ]);
    const bytes = await (
      await import("node:fs/promises")
    ).readFile(await download.path());
    assert.equal(bytes.toString("ascii", 1, 4), "PNG");
    assert.equal(bytes.readUInt32BE(16), 64);
    assert.deepEqual(errors, []);
  },
);
