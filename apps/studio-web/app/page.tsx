"use client";
import DeviceProfile from "./DeviceProfile";
import { useEffect, useState, useRef } from "react";
import {
  type Edit,
  type Picture,
  canvas,
  openImage,
  develop,
  neutral,
  project,
} from "./engine";
import { encode, pdf, slices } from "@omnilens/design-engine";
import { gallery, analyze, match } from "@omnilens/framed-engine";
import { direct } from "@omnilens/futuristic-lab";
const groups = ["Develop", "Depth", "Design", "Frame"];
function download(blob: Blob, name: string) {
  const a = document.createElement("a");
  a.download = name;
  a.href = URL.createObjectURL(blob);
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 30000);
}
export default function Studio() {
  const output = useRef<HTMLCanvasElement>(null),
    picker = useRef<HTMLInputElement>(null),
    video = useRef<HTMLVideoElement>(null);
  const [ratio, setRatio] = useState(1);
  const [cameraRatio, setCameraRatio] = useState(1);
  const [guides, setGuides] = useState(false);
  const [pic, setPic] = useState<Picture>(),
    [edit, set] = useState(neutral),
    [history, historySet] = useState<Edit[]>([]),
    [redo, redoSet] = useState<Edit[]>([]);
  const [tab, choose] = useState(0),
    [status, say] = useState("Ready"),
    [busy, lock] = useState(false),
    [reference, refSet] = useState<ImageData>(),
    [before, compare] = useState(false);
  const [format, fmt] = useState<"png" | "jpeg" | "webp" | "pdf">("png"),
    [slides, split] = useState(1),
    [camera, live] = useState(false),
    [coach, cue] = useState("");
  const [files, queue] = useState<File[]>([]),
    [url, link] = useState("");
  const change = (patch: Partial<Edit>) => {
    historySet([...history.slice(-64), edit]);
    redoSet([]);
    set({ ...edit, ...patch });
  };
  function undo() {
    if (history.length) {
      redoSet([...redo, edit]);
      set(history.at(-1)!);
      historySet(history.slice(0, -1));
    }
  }
  function forward() {
    if (redo.length) {
      historySet([...history, edit]);
      set(redo.at(-1)!);
      redoSet(redo.slice(0, -1));
    }
  }
  async function work(action: () => Promise<void>) {
    lock(true);
    say("Processing…");
    try {
      await action();
    } catch (err) {
      say(String(err));
    } finally {
      lock(false);
    }
  }
  async function load(file: File, settings = neutral) {
    const picture = await openImage(file);
    historySet([]);
    redoSet([]);
    set(settings);
    setPic(picture);
    compare(false);
    live(false);
  }
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if ((e.target as HTMLElement).tagName === "INPUT") return;
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "z") {
        e.preventDefault();
        if (e.shiftKey) forward();
        else undo();
      }
      if (e.key === "\\") compare((v) => !v);
      if (e.key.toLowerCase() === "l") choose(1);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });
  useEffect(() => {
    if (!pic) return;
    let abort = false;
    lock(true);
    say("Rendering…");
    const id = setTimeout(() => {
      develop(pic, before ? neutral : edit, reference)
        .then((c) => {
          if (abort) return;
          const view = output.current!;
          setRatio(c.width / c.height);
          view.width = c.width;
          view.height = c.height;
          view.getContext("2d")!.drawImage(c, 0, 0);
          say(before ? "Original" : "Ready");
        })
        .catch((e) => {
          if (!abort) say(String(e));
        })
        .finally(() => {
          if (!abort) lock(false);
        });
    }, 100);
    return () => {
      abort = true;
      clearTimeout(id);
    };
  }, [pic, edit, before, reference]);
  useEffect(() => {
    if (!camera) return;
    let media: MediaStream | undefined,
      closed = false;
    const ctx = canvas(192, 144).getContext("2d", {
      willReadFrequently: true,
    })!;
    const ref = reference && analyze(reference);
    navigator.mediaDevices
      .getUserMedia({ video: { facingMode: "environment" }, audio: false })
      .then((stream) => {
        if (closed) {
          stream.getTracks().forEach((t) => t.stop());
          return;
        }
        media = stream;
        video.current!.srcObject = stream;
      })
      .catch((e) => {
        live(false);
        say(String(e));
      });
    const id = setInterval(() => {
      if (!ref || !video.current?.videoWidth) return;
      ctx.drawImage(video.current, 0, 0, 192, 144);
      const m = match(ref, analyze(ctx.getImageData(0, 0, 192, 144)));
      cue(m.score + "%   " + m.cue);
    }, 140);
    return () => {
      closed = true;
      clearInterval(id);
      media?.getTracks().forEach((t) => t.stop());
    };
  }, [camera, reference]);
  async function save(image: HTMLCanvasElement, name: string) {
    const parts = slices(image, slides);
    if (format === "pdf") {
      download(await pdf(parts), name + ".pdf");
      return;
    }
    for (const [i, c] of parts.entries())
      download(
        await encode(c, format),
        name + (slides > 1 ? "-" + (i + 1) : "") + "." + format,
      );
  }
  async function referenceLoad(source: File | string) {
    const bitmap = await gallery(source),
      context = canvas(192, 144).getContext("2d")!;
    context.drawImage(bitmap, 0, 0, 192, 144);
    bitmap.close();
    refSet(context.getImageData(0, 0, 192, 144));
    say("Reference loaded");
  }
  function slider(
    key: keyof Edit,
    label: string,
    min: number,
    max: number,
    step = 1,
  ) {
    return (
      <label className="range">
        <span>
          {label}
          <b>{String(edit[key])}</b>
        </span>
        <input
          aria-label={label}
          type="range"
          min={min}
          max={max}
          step={step}
          value={Number(edit[key])}
          onChange={(e) => change({ [key]: +e.target.value })}
        />
      </label>
    );
  }
  return (
    <main
      onDragOver={(e) => e.preventDefault()}
      onDrop={(e) => {
        e.preventDefault();
        const f = Array.from(e.dataTransfer.files);
        if (f.length) {
          queue(f);
          work(() => load(f[0]));
        }
      }}
    >
      <header>
        <strong>
          <i>◉</i> OmniLens <small>STUDIO</small>
        </strong>
        <div className="tools">
          <DeviceProfile />
          <button onClick={() => picker.current?.click()}>Open</button>
          <input
            hidden
            ref={picker}
            aria-label="Photo files"
            type="file"
            multiple
            accept="image/*,.dng,.arw,.nef,.cr2"
            onChange={(e) => {
              const f = Array.from(e.target.files ?? []);
              if (f.length) {
                queue(f);
                work(() => load(f[0]));
              }
              e.target.value = "";
            }}
          />
          <button
            onClick={() =>
              work(async () => {
                const last = await project();
                if (last) {
                  queue([]);
                  await load(last.file, last.edit);
                } else say("No saved project");
              })
            }
          >
            Restore
          </button>
          <button
            className="project-save"
            data-saved={status === "Saved on device"}
            aria-label="Save"
            disabled={!pic || busy}
            onClick={() =>
              work(async () => {
                await project({ file: pic!.original, edit });
                say("Saved on device");
              })
            }
          >
            <span aria-hidden="true">◆</span>
            {status === "Saved on device" ? "Saved" : "Save"}
          </button>
          <button
            className="primary"
            disabled={
              !pic ||
              busy ||
              camera ||
              before ||
              !["Ready", "Saved on device", "Exported"].includes(status)
            }
            onClick={() =>
              work(async () => {
                await save(output.current!, "OmniLens");
                say("Exported");
              })
            }
          >
            Export ↗
          </button>
        </div>
      </header>
      <section>
        <article>
          <nav>
            <span>{pic?.name ?? "Workspace"}</span>
            <button aria-pressed={guides} disabled={!pic && !camera}
              onClick={() => setGuides(!guides)}>Thirds</button>
            <button disabled={!history.length} onClick={undo}>
              Undo
            </button>
            <button disabled={!redo.length} onClick={forward}>
              Redo
            </button>
            <button
              aria-pressed={before}
              disabled={!pic}
              onClick={() => compare(!before)}
            >
              Before
            </button>
          </nav>
          <div className="stage" data-guides={guides && Boolean(pic || camera)} style={{ "--frame-ratio": camera ? cameraRatio : ratio } as React.CSSProperties}>
            <canvas hidden={!pic || camera} ref={output} />
            <video onResize={(event) => {
              const source = event.currentTarget;
              if (camera && source.videoHeight) setCameraRatio(source.videoWidth / source.videoHeight);
            }} hidden={!camera} autoPlay playsInline muted ref={video} />
            {camera && <div className="cue">{coach}</div>}
            {!pic && !camera && (
              <div className="welcome">
                <div className="iris">
                  {Array.from({ length: 12 }, (_, i) => (
                    <em
                      key={i}
                      style={{
                        transform:
                          "rotate(" + i * 30 + "deg) translateY(-29px)",
                      }}
                    />
                  ))}
                </div>
                <h1>Open a photograph</h1>
                <p>Drop a RAW or image file here to start editing.</p>
                <button
                  className="primary"
                  onClick={() => picker.current?.click()}
                >
                  Browse files
                </button>
              </div>
            )}
          </div>
          <footer>
            <span role="status">{status}</span>
            <span>{pic ? pic.w + " × " + pic.h : "Local processing"}</span>
          </footer>
        </article>
        <aside>
          <div className="tabs">
            {groups.map((g, i) => (
              <button
                key={g}
                aria-pressed={tab === i}
                onClick={() => choose(i)}
              >
                {g}
              </button>
            ))}
          </div>
          <fieldset disabled={!pic && tab !== 3}>
            {tab === 0 && (
              <>
                <h2>Light & color</h2>
                {slider("exposure", "Exposure", -4, 4, 0.1)}
                {slider("lift", "Curve midpoint", -80, 80)}
                {slider("contrast", "Contrast", 0, 200)}
                {slider("saturation", "Saturation", 0, 200)}
                {slider("detail", "Sharpen", 0, 150)}
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    try {
                      const op = direct(
                        String(new FormData(e.currentTarget).get("cmd")),
                        "base",
                      );
                      if (op.action === "undo") undo();
                      else if (op.action === "redo") forward();
                      else if (
                        op.action === "apply" &&
                        op.operation.kind === "exposure"
                      )
                        change({ exposure: op.operation.ev });
                      else say("Use exposure, undo or redo");
                    } catch {
                      say("Try exposure minus 1");
                    }
                  }}
                >
                  <input name="cmd" placeholder="Command · exposure minus 1" />
                </form>
              </>
            )}
            {tab === 1 && (
              <>
                <h2>Depth & lighting</h2>
                <p>
                  Uses the local Depth Anything model. First use downloads
                  weights.
                </p>
                {slider("light", "Light intensity", 0, 100)}
                {slider("angle", "Light position", 0, 100)}
                {slider("blur", "Lens blur", 0, 16)}
                {slider("shift", "Parallax", -60, 60)}
              </>
            )}
            {tab === 2 && (
              <>
                <h2>Composition</h2>
                <input
                  placeholder="Add a title"
                  value={edit.title}
                  onChange={(e) => change({ title: e.target.value })}
                />
                <label>
                  <input
                    type="checkbox"
                    checked={edit.cut}
                    onChange={() => change({ cut: !edit.cut })}
                  />{" "}
                  AI cutout
                </label>
                <label>
                  <input
                    type="checkbox"
                    checked={edit.behind}
                    onChange={() => change({ behind: !edit.behind })}
                  />{" "}
                  Text behind subject
                </label>
                <p>
                  Cutout downloads U²-Netp on first use. Transparent backgrounds
                  are preserved in PNG.
                </p>
              </>
            )}
            {tab === 3 && (
              <>
                <h2>Framing coach</h2>
                <input
                  aria-label="Reference file"
                  type="file"
                  accept="image/*"
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) work(() => referenceLoad(f));
                  }}
                />
                <input
                  value={url}
                  onChange={(e) => link(e.target.value)}
                  placeholder="Pinterest image URL"
                />
                <button onClick={() => work(() => referenceLoad(url))}>
                  Load reference
                </button>
                {reference && pic && slider("match", "Match color", 0, 100)}
                <button onClick={() => live(!camera)}>
                  {camera ? "Stop camera" : "Start camera"}
                </button>
                {camera && (
                  <button
                    onClick={() =>
                      work(async () => {
                        const v = video.current!,
                          c = canvas(v.videoWidth, v.videoHeight);
                        c.getContext("2d")!.drawImage(v, 0, 0);
                        queue([]);
                        await load(
                          new File([await encode(c, "png")], "Capture.png"),
                        );
                      })
                    }
                  >
                    Capture
                  </button>
                )}
              </>
            )}
            <button onClick={() => change(neutral)}>Reset edits</button>
          </fieldset>
          <div className="export">
            <h2>Output</h2>
            <label>
              Format
              <select
                value={format}
                onChange={(e) => fmt(e.target.value as typeof format)}
              >
                {["png", "jpeg", "webp", "pdf"].map((f) => (
                  <option key={f} value={f}>
                    {f.toUpperCase()}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Slides
              <select value={slides} onChange={(e) => split(+e.target.value)}>
                {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((i) => (
                  <option key={i}>{i}</option>
                ))}
              </select>
            </label>
            {files.length > 1 && (
              <button
                disabled={busy}
                onClick={() =>
                  work(async () => {
                    for (const [i, f] of files.entries())
                      await save(
                        await develop(await openImage(f), edit, reference),
                        "Batch-" + (i + 1),
                      );
                    say("Exported");
                  })
                }
              >
                Export {files.length} files
              </button>
            )}
          </div>
        </aside>
      </section>
    </main>
  );
}
