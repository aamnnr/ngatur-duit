// Menjalankan Worker AI di komputer dengan Deno (`deno task dev`) dan untuk tes. Deploy produksi lewat Cloudflare (wrangler.toml).
// Logika AI tetap di src/ (sama persis dengan yang dites); file ini hanya mengisi env dan KV.

import worker from "./src/index.ts";
import type { Env, Kv } from "./src/env.ts";

/** Batas harian di Deno KV; key disimpan di bawah ["duitku", ...] dan kedaluwarsa otomatis. */
export function denoKvStore(kv: Deno.Kv): Kv {
  return {
    async get(key) {
      const r = await kv.get<string>(["duitku", key]);
      return r.value ?? null;
    },
    async put(key, value, options) {
      const expireIn = options?.expirationTtl ? options.expirationTtl * 1000 : undefined;
      await kv.set(["duitku", key], value, expireIn ? { expireIn } : undefined);
    },
  };
}

/** Env Worker dari environment variables (dari worker/.env saat `deno task dev`). */
export function envFromDeno(usage?: Kv): Env {
  const get = (name: string) => Deno.env.get(name) || undefined;
  return {
    GEMINI_API_KEY: get("GEMINI_API_KEY"),
    APP_TOKEN: get("APP_TOKEN"),
    GEMINI_MODEL: get("GEMINI_MODEL") ?? "gemini-flash-latest",
    APP_TIMEZONE: get("APP_TIMEZONE") ?? "Asia/Jakarta",
    AI_DAILY_LIMIT: get("AI_DAILY_LIMIT") ?? "50",
    AI_USAGE: usage,
  };
}

export function createHandler(usage?: Kv): (req: Request) => Promise<Response> {
  return (req) => worker.fetch(req, envFromDeno(usage));
}

/** Buka Deno KV bila tersedia; tanpa KV, Worker tetap jalan hanya tanpa batas harian. */
async function openUsageStore(): Promise<Kv | undefined> {
  try {
    return denoKvStore(await Deno.openKv());
  } catch (e) {
    console.warn("Deno KV tidak tersedia, batas harian AI dimatikan:", e instanceof Error ? e.message : e);
    return undefined;
  }
}

if (import.meta.main) {
  Deno.serve(createHandler(await openUsageStore()));
}
