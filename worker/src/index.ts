// Worker AI Duitku (Cloudflare Workers, lihat wrangler.toml). Menggantikan Supabase Edge Functions:
//   POST /ai-assistant  → asisten chat (draf transaksi atau jawaban)
//   POST /scan-receipt  → baca foto struk menjadi draf pengeluaran
// Tanpa database: kunci Gemini disimpan sebagai secret, pemakaian harian di KV (opsional).

import { assistant } from "./assistant.ts";
import { scanReceipt } from "./scan.ts";
import { corsHeaders, errorResponse, json } from "./http.ts";
import { requireApp } from "./guard.ts";
import { type Env, setEnv } from "./env.ts";

const routes: Record<string, (req: Request) => Promise<Response>> = {
  "/ai-assistant": assistant,
  "/scan-receipt": scanReceipt,
};

export default {
  async fetch(req: Request, env: Env): Promise<Response> {
    setEnv(env);
    if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
    const path = new URL(req.url).pathname.replace(/\/+$/, "");
    if (path === "" || path === "/health") return json({ ok: true, service: "duitku-ai" });
    const handler = routes[path];
    if (!handler) return json({ error: { code: "not_found", message: "Alamat tidak dikenal." } }, 404);
    if (req.method !== "POST") return json({ error: { code: "method", message: "Gunakan POST." } }, 405);
    try {
      requireApp(req);
      return await handler(req);
    } catch (err) {
      return errorResponse(err);
    }
  },
};
