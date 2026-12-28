export interface GenerativeProvider {
  generate(prompt: string, signal?: AbortSignal): Promise<Blob>;
}
export type Workflow = Record<
  string,
  { class_type: string; inputs: Record<string, unknown> }
>;
export function comfy(
  workflow: Workflow,
  positive: string,
  port = 8188,
): GenerativeProvider {
  if (!workflow[positive] || typeof workflow[positive].inputs.text !== "string")
    throw Error("Missing text conditioning input");
  const base = new URL("http://127.0.0.1:" + port);
  const call = async (path: string, signal?: AbortSignal, body?: unknown) => {
    const response = await fetch(new URL(path, base), {
      signal,
      redirect: "error",
      method: body ? "POST" : "GET",
      headers: body ? { "Content-Type": "application/json" } : {},
      body: body ? JSON.stringify(body) : undefined,
    });
    if (!response.ok) throw Error("ComfyUI HTTP " + response.status);
    return response;
  };
  return {
    async generate(prompt, signal) {
      const graph = structuredClone(workflow);
      graph[positive]!.inputs.text = prompt;
      const id = (
        await (await call("/prompt", signal, { prompt: graph })).json()
      ).prompt_id;
      if (!id) throw Error("Workflow rejected");
      for (let i = 0; i < 300; i++) {
        signal?.throwIfAborted();
        const history = (
          await (
            await call("/history/" + encodeURIComponent(id), signal)
          ).json()
        )[id];
        if (history?.status?.status_str === "error")
          throw Error("Workflow failed");
        for (const o of Object.values(history?.outputs ?? {}) as {
          images?: Record<string, string>[];
        }[]) {
          const image = o.images?.[0];
          if (image?.filename)
            return (
              await call("/view?" + new URLSearchParams(image), signal)
            ).blob();
        }
        await new Promise((r) => setTimeout(r, 1000));
      }
      throw Error("Generation timed out");
    },
  };
}
// Caller owns the non-extractable wrapping key. Credentials are bound to one exact endpoint.
export async function byok(
  endpoint: string,
  token: string,
  key: CryptoKey,
): Promise<GenerativeProvider> {
  const url = new URL(endpoint);
  if (
    url.protocol !== "https:" ||
    url.username ||
    url.password ||
    !token ||
    key.extractable
  )
    throw Error("Expected HTTPS, token and non-exportable key");
  const encoder = new TextEncoder();
  const params = {
    name: "AES-GCM",
    iv: crypto.getRandomValues(new Uint8Array(12)),
    additionalData: encoder.encode(url.href),
  };
  const encrypted = await crypto.subtle.encrypt(
    params,
    key,
    encoder.encode(token),
  );
  token = "";
  return {
    async generate(prompt, signal) {
      const auth = new TextDecoder().decode(
        await crypto.subtle.decrypt(params, key, encrypted),
      );
      const r = await fetch(url, {
        method: "POST",
        signal,
        redirect: "error",
        credentials: "omit",
        headers: {
          "Content-Type": "application/json",
          Authorization: "Bearer " + auth,
        },
        body: JSON.stringify({ prompt }),
      });
      if (!r.ok || !r.headers.get("content-type")?.startsWith("image/"))
        throw Error("Expected successful image response");
      return r.blob();
    },
  };
}
