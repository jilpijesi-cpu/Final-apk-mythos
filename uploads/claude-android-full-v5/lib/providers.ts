import { fetch as streamFetch } from "expo/fetch";

// Deteksi penyedia AI dari bentuk key API + klien chat nyata (tanpa SDK, hanya fetch).

export type ProviderId =
  | "openai" | "anthropic" | "gemini" | "openrouter" | "groq" | "deepseek" | "xai"
  | "mistral" | "nvidia" | "cohere" | "perplexity" | "cerebras" | "fireworks" | "together";

export type Protocol = "openai" | "anthropic";

export type Provider = {
  id: ProviderId;
  name: string;
  protocol: Protocol;
  baseUrl: string;
  defaultModel: string;
  prefer?: RegExp[];
  /** Penyedia tanpa endpoint /models: key diverifikasi lewat chat kecil. */
  verifyByChat?: boolean;
};

export const PROVIDERS: Record<ProviderId, Provider> = {
  openai: { id: "openai", name: "OpenAI", protocol: "openai", baseUrl: "https://api.openai.com/v1", defaultModel: "gpt-4o", prefer: [/^gpt-5(\.\d+)?$/, /^gpt-4o$/, /^gpt-4\.1$/, /^gpt-4o-mini$/] },
  anthropic: { id: "anthropic", name: "Anthropic (Claude)", protocol: "anthropic", baseUrl: "https://api.anthropic.com/v1", defaultModel: "claude-sonnet-4-5", prefer: [/sonnet/, /haiku/, /opus/] },
  gemini: { id: "gemini", name: "Google Gemini", protocol: "openai", baseUrl: "https://generativelanguage.googleapis.com/v1beta/openai", defaultModel: "gemini-2.5-flash", prefer: [/^gemini-2\.5-flash$/, /^gemini-[\d.]+-flash$/, /^gemini-/] },
  openrouter: { id: "openrouter", name: "OpenRouter", protocol: "openai", baseUrl: "https://openrouter.ai/api/v1", defaultModel: "openrouter/auto", prefer: [/^openrouter\/auto$/] },
  groq: { id: "groq", name: "Groq", protocol: "openai", baseUrl: "https://api.groq.com/openai/v1", defaultModel: "llama-3.3-70b-versatile", prefer: [/llama-3\.3-70b/, /llama/] },
  deepseek: { id: "deepseek", name: "DeepSeek", protocol: "openai", baseUrl: "https://api.deepseek.com/v1", defaultModel: "deepseek-chat", prefer: [/^deepseek-chat$/] },
  xai: { id: "xai", name: "xAI (Grok)", protocol: "openai", baseUrl: "https://api.x.ai/v1", defaultModel: "grok-4", prefer: [/^grok-4$/, /^grok-/] },
  mistral: { id: "mistral", name: "Mistral", protocol: "openai", baseUrl: "https://api.mistral.ai/v1", defaultModel: "mistral-large-latest", prefer: [/^mistral-large-latest$/, /^mistral-medium/] },
  nvidia: { id: "nvidia", name: "NVIDIA NIM", protocol: "openai", baseUrl: "https://integrate.api.nvidia.com/v1", defaultModel: "meta/llama-3.3-70b-instruct", prefer: [/llama-3\.3-70b-instruct/, /instruct/] },
  cohere: { id: "cohere", name: "Cohere", protocol: "openai", baseUrl: "https://api.cohere.ai/compatibility/v1", defaultModel: "command-a-03-2025", prefer: [/^command-a/, /^command-r-plus/] },
  perplexity: { id: "perplexity", name: "Perplexity", protocol: "openai", baseUrl: "https://api.perplexity.ai", defaultModel: "sonar", prefer: [/^sonar$/], verifyByChat: true },
  cerebras: { id: "cerebras", name: "Cerebras", protocol: "openai", baseUrl: "https://api.cerebras.ai/v1", defaultModel: "llama-3.3-70b", prefer: [/llama-3\.3-70b/, /llama/] },
  fireworks: { id: "fireworks", name: "Fireworks AI", protocol: "openai", baseUrl: "https://api.fireworks.ai/inference/v1", defaultModel: "accounts/fireworks/models/llama-v3p3-70b-instruct", prefer: [/llama-v3p3-70b/, /instruct/] },
  together: { id: "together", name: "Together AI", protocol: "openai", baseUrl: "https://api.together.xyz/v1", defaultModel: "meta-llama/Llama-3.3-70B-Instruct-Turbo", prefer: [/Llama-3\.3-70B-Instruct-Turbo$/, /Instruct/] },
};

const NON_CHAT = /embed|whisper|tts|dall-e|image|moderation|rerank|audio|realtime|transcribe|guard|speech|imagen|veo|aqa|vision-preview/i;

/** Tebak kandidat penyedia dari awalan/format key (belum diverifikasi). */
export function guessProviders(rawKey: string): ProviderId[] {
  const key = rawKey.trim();
  if (key.startsWith("sk-ant-")) return ["anthropic"];
  if (key.startsWith("sk-or-")) return ["openrouter"];
  if (key.startsWith("AIza")) return ["gemini"];
  if (key.startsWith("gsk_")) return ["groq"];
  if (key.startsWith("xai-")) return ["xai"];
  if (key.startsWith("pplx-")) return ["perplexity"];
  if (key.startsWith("nvapi-")) return ["nvidia"];
  if (key.startsWith("csk-")) return ["cerebras"];
  if (key.startsWith("fw_")) return ["fireworks"];
  if (/^sk-[a-f0-9]{32}$/.test(key)) return ["deepseek", "openai"];
  if (key.startsWith("sk-")) return ["openai"];
  if (/^[a-f0-9]{64}$/.test(key)) return ["together"];
  if (/^[A-Za-z0-9]{40}$/.test(key)) return ["cohere"];
  if (/^[A-Za-z0-9]{32}$/.test(key)) return ["mistral"];
  // Format tidak dikenal: coba semua penyedia.
  return Object.keys(PROVIDERS) as ProviderId[];
}

export type VerifyResult = {
  ok: boolean;
  /** true bila server menolak key (401/403); false bila hanya masalah jaringan/kuota. */
  rejected: boolean;
  models: string[];
  message?: string;
};

async function request(url: string, init: RequestInit, timeoutMs = 25000): Promise<Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...init, signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }
}

function authHeaders(provider: Provider, key: string): Record<string, string> {
  if (provider.protocol === "anthropic") {
    return {
      "x-api-key": key,
      "anthropic-version": "2023-06-01",
      "anthropic-dangerous-direct-browser-access": "true",
      "content-type": "application/json",
    };
  }
  return { Authorization: `Bearer ${key}`, "content-type": "application/json" };
}

function cleanModelId(id: string) {
  return id.replace(/^models\//, "");
}

async function readError(res: Response): Promise<string> {
  try {
    const body = await res.json();
    const msg = body?.error?.message ?? body?.message ?? body?.detail ?? body?.error;
    if (typeof msg === "string") return msg;
    if (msg) return JSON.stringify(msg).slice(0, 300);
  } catch { /* abaikan */ }
  return `HTTP ${res.status}`;
}

/** Verifikasi key ke penyedia dan ambil daftar model chat. */
export async function verifyKey(providerId: ProviderId, rawKey: string): Promise<VerifyResult> {
  const provider = PROVIDERS[providerId];
  const key = rawKey.trim();
  try {
    if (provider.verifyByChat) {
      const res = await request(`${provider.baseUrl}/chat/completions`, {
        method: "POST",
        headers: authHeaders(provider, key),
        body: JSON.stringify({ model: provider.defaultModel, max_tokens: 1, messages: [{ role: "user", content: "hi" }] }),
      });
      if (res.status === 401 || res.status === 403) return { ok: false, rejected: true, models: [], message: await readError(res) };
      if (!res.ok) return { ok: false, rejected: false, models: [], message: await readError(res) };
      return { ok: true, rejected: false, models: ["sonar", "sonar-pro", "sonar-reasoning", "sonar-reasoning-pro", "sonar-deep-research"] };
    }
    const url = provider.protocol === "anthropic" ? `${provider.baseUrl}/models?limit=100` : `${provider.baseUrl}/models`;
    const res = await request(url, { method: "GET", headers: authHeaders(provider, key) });
    if (res.status === 401 || res.status === 403 || res.status === 400 && providerId === "gemini") {
      return { ok: false, rejected: true, models: [], message: await readError(res) };
    }
    if (!res.ok) return { ok: false, rejected: res.status === 404 ? true : false, models: [], message: await readError(res) };
    const body = await res.json();
    const list: any[] = Array.isArray(body) ? body : Array.isArray(body?.data) ? body.data : Array.isArray(body?.models) ? body.models : [];
    const models = list
      .map((m) => (typeof m === "string" ? m : m?.id ?? m?.name))
      .filter((id): id is string => typeof id === "string")
      .map(cleanModelId)
      .filter((id) => !NON_CHAT.test(id));
    return { ok: true, rejected: false, models: Array.from(new Set(models)) };
  } catch (e: any) {
    return { ok: false, rejected: false, models: [], message: e?.name === "AbortError" ? "Waktu habis saat menghubungi server" : "Tidak bisa terhubung ke internet" };
  }
}

export function pickModel(providerId: ProviderId, models: string[]): string {
  const provider = PROVIDERS[providerId];
  for (const re of provider.prefer ?? []) {
    const hit = models.find((m) => re.test(m));
    if (hit) return hit;
  }
  return models[0] ?? provider.defaultModel;
}

export type Detection = {
  providerId: ProviderId | null;
  models: string[];
  model: string;
  /** true = server penyedia menerima key. false = format cocok tapi belum bisa diverifikasi (mis. offline). */
  verified: boolean;
  message?: string;
};

/** Deteksi otomatis penyedia dari key: tebak dari format, lalu verifikasi ke server. */
export async function detectProvider(rawKey: string): Promise<Detection> {
  const key = rawKey.trim();
  const none: Detection = { providerId: null, models: [], model: "", verified: false };
  if (key.length < 8 || /\s/.test(key)) return { ...none, message: "Key tidak valid" };
  const candidates = guessProviders(key);
  const results = await Promise.all(candidates.map(async (id) => ({ id, r: await verifyKey(id, key) })));
  const accepted = results.find((x) => x.r.ok);
  if (accepted) {
    return { providerId: accepted.id, models: accepted.r.models, model: pickModel(accepted.id, accepted.r.models), verified: true };
  }
  const allRejected = results.every((x) => x.r.rejected);
  if (candidates.length <= 2 && !allRejected) {
    const first = results[0];
    return { providerId: first.id, models: [], model: PROVIDERS[first.id].defaultModel, verified: false, message: first.r.message };
  }
  return { ...none, message: allRejected ? "Key ditolak oleh semua penyedia yang dikenal" : results.find((x) => x.r.message)?.r.message };
}

export type ChatTurn = { role: "user" | "assistant"; content: string };

export async function sendChat(opts: {
  providerId: ProviderId;
  key: string;
  model: string;
  messages: ChatTurn[];
  system?: string;
}): Promise<string> {
  const provider = PROVIDERS[opts.providerId];
  // Buang pesan kosong dan pastikan percakapan diawali pesan pengguna.
  const turns = opts.messages.filter((m) => m.content.trim().length > 0);
  while (turns.length && turns[0].role !== "user") turns.shift();
  if (!turns.length) throw new Error("Tidak ada pesan untuk dikirim");

  if (provider.protocol === "anthropic") {
    const res = await request(`${provider.baseUrl}/messages`, {
      method: "POST",
      headers: authHeaders(provider, opts.key),
      body: JSON.stringify({ model: opts.model, max_tokens: 4096, ...(opts.system ? { system: opts.system } : {}), messages: turns }),
    }, 90000);
    if (!res.ok) throw new Error(`${provider.name}: ${await readError(res)}`);
    const body = await res.json();
    const text = (body?.content ?? []).filter((b: any) => b?.type === "text").map((b: any) => b.text).join("\n").trim();
    return text || "(Balasan kosong)";
  }

  const messages = [...(opts.system ? [{ role: "system", content: opts.system }] : []), ...turns];
  const res = await request(`${provider.baseUrl}/chat/completions`, {
    method: "POST",
    headers: authHeaders(provider, opts.key),
    body: JSON.stringify({ model: opts.model, messages, stream: false }),
  }, 90000);
  if (!res.ok) throw new Error(`${provider.name}: ${await readError(res)}`);
  const body = await res.json();
  const content = body?.choices?.[0]?.message?.content;
  const text = typeof content === "string"
    ? content
    : Array.isArray(content) ? content.map((p: any) => p?.text ?? "").join("") : "";
  return text.trim() || "(Balasan kosong)";
}

/**
 * Chat dengan streaming: onDelta dipanggil untuk setiap potongan teks yang tiba.
 * Mengembalikan teks lengkap. Bila signal di-abort, mengembalikan teks yang sudah diterima.
 */
export async function streamChat(opts: {
  providerId: ProviderId;
  key: string;
  model: string;
  messages: ChatTurn[];
  system?: string;
  signal?: AbortSignal;
  onDelta: (chunk: string, kind: "text" | "think") => void;
}): Promise<string> {
  const provider = PROVIDERS[opts.providerId];
  const turns = opts.messages.filter((m) => m.content.trim().length > 0);
  while (turns.length && turns[0].role !== "user") turns.shift();
  if (!turns.length) throw new Error("Tidak ada pesan untuk dikirim");

  const anthropic = provider.protocol === "anthropic";
  const url = anthropic ? `${provider.baseUrl}/messages` : `${provider.baseUrl}/chat/completions`;
  const body = anthropic
    ? { model: opts.model, max_tokens: 4096, stream: true, ...(opts.system ? { system: opts.system } : {}), messages: turns }
    : { model: opts.model, stream: true, messages: [...(opts.system ? [{ role: "system", content: opts.system }] : []), ...turns] };

  let full = "";
  try {
    const res: any = await streamFetch(url, {
      method: "POST",
      headers: authHeaders(provider, opts.key),
      body: JSON.stringify(body),
      signal: opts.signal,
    });
    if (!res.ok) throw new Error(`${provider.name}: ${await readError(res)}`);
    if (!res.body) {
      // Platform tanpa stream: ambil sekaligus.
      const text = await sendChat(opts);
      opts.onDelta(text, "text");
      return text;
    }
    const reader = res.body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";
    let event = "";
    const handle = (data: string) => {
      if (!data || data === "[DONE]") return;
      let json: any;
      try { json = JSON.parse(data); } catch { return; }
      if (anthropic) {
        if (event === "error" || json?.type === "error") throw new Error(`${provider.name}: ${json?.error?.message ?? "Kesalahan stream"}`);
        if (json?.type === "content_block_delta" && json?.delta?.type === "text_delta" && json.delta.text) {
          full += json.delta.text;
          opts.onDelta(json.delta.text, "text");
        } else if (json?.type === "content_block_delta" && json?.delta?.type === "thinking_delta" && json.delta.thinking) {
          opts.onDelta(json.delta.thinking, "think");
        }
      } else {
        if (json?.error) throw new Error(`${provider.name}: ${json.error.message ?? "Kesalahan stream"}`);
        const delta = json?.choices?.[0]?.delta;
        const thought = delta?.reasoning_content ?? delta?.reasoning;
        if (typeof thought === "string" && thought) opts.onDelta(thought, "think");
        const piece = delta?.content;
        if (typeof piece === "string" && piece) {
          full += piece;
          opts.onDelta(piece, "text");
        }
      }
    };
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split(/\r?\n/);
      buffer = lines.pop() ?? "";
      for (const line of lines) {
        if (line.startsWith("event:")) event = line.slice(6).trim();
        else if (line.startsWith("data:")) handle(line.slice(5).trim());
        else if (line === "") event = "";
      }
    }
    if (buffer.startsWith("data:")) handle(buffer.slice(5).trim());
    return full || "(Balasan kosong)";
  } catch (e: any) {
    if (opts.signal?.aborted) return full;
    if (full) return full; // koneksi putus di tengah jalan: simpan yang sudah tiba
    throw e;
  }
}
