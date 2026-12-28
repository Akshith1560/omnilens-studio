import { execFile, spawn } from "node:child_process";
import { promisify } from "node:util";
import { once } from "node:events";
import { direct, parallax } from "./index.ts";
export async function whisper(wav: string, model: string, layer: string) {
  const { stdout } = await promisify(execFile)(
    "whisper-cli",
    ["-m", model, "-f", wav, "-nt", "-np", "-l", "en"],
    { timeout: 120000 },
  );
  return direct(stdout, layer);
}
export async function movie(
  file: string,
  rgba: Uint8ClampedArray,
  depth: Uint8ClampedArray,
  width: number,
  frames = 48,
) {
  const height = depth.length / width;
  if (
    !Number.isInteger(height) ||
    width % 2 ||
    height % 2 ||
    frames < 2 ||
    !Number.isInteger(frames) ||
    rgba.length !== 4 * depth.length
  )
    throw Error("Expected even frame dimensions");
  const process = spawn(
    "ffmpeg",
    [
      "-v",
      "error",
      "-nostdin",
      "-f",
      "rawvideo",
      "-pix_fmt",
      "rgba",
      "-s",
      width + "x" + height,
      "-framerate",
      "24",
      "-i",
      "pipe:0",
      "-an",
      "-c:v",
      "libx264",
      "-pix_fmt",
      "yuv420p",
      "-movflags",
      "+faststart",
      "-n",
      file,
    ],
    { stdio: ["pipe", "ignore", "inherit"] },
  );
  const close = once(process, "close");
  for (let i = 0; i < frames; i++) {
    const t = (i * 2 * Math.PI) / frames;
    const frame = parallax(
      rgba,
      depth,
      width,
      Math.sin(t) * width * 0.06,
      Math.cos(t) * height * 0.025,
    );
    if (!process.stdin.write(frame)) await once(process.stdin, "drain");
  }
  process.stdin.end();
  if ((await close)[0] !== 0) throw Error("MP4 export failed");
}
