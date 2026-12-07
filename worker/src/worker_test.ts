import { assertEquals } from "jsr:@std/assert@1";
import worker from "./index.ts";
import type { Env, Kv } from "./env.ts";

class MemoryKv implements Kv {
  data = new Map<string, string>();
  get(key: string) {
    return Promise.resolve(this.data.get(key) ?? null);
  }
  put(key: string, value: string) {
    this.data.set(key, value);
    return Promise.resolve();
  }
}

const post = (path: string, token?: string, body: unknown = {}) =>
  new Request(`https://duitku-ai.example.workers.dev${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json", ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: JSON.stringify(body),
  });

Deno.test("health tanpa token", async () => {
  const res = await worker.fetch(new Request("https://x.dev/health"), { APP_TOKEN: "rahasia" });
  assertEquals(res.status, 200);
});

Deno.test("tanpa token atau token salah ditolak", async () => {
  const env: Env = { APP_TOKEN: "rahasia", GEMINI_API_KEY: "k" };
  assertEquals((await worker.fetch(post("/ai-assistant"), env)).status, 401);
  assertEquals((await worker.fetch(post("/ai-assistant", "salah!!"), env)).status, 401);
});

Deno.test("server tanpa APP_TOKEN menolak semua permintaan", async () => {
  assertEquals((await worker.fetch(post("/ai-assistant", "apa-saja"), {})).status, 503);
});

Deno.test("pesan kosong dijawab 400 sebelum memanggil Gemini", async () => {
  const res = await worker.fetch(post("/ai-assistant", "rahasia", { message: " " }), { APP_TOKEN: "rahasia" });
  assertEquals(res.status, 400);
});

Deno.test("jatah harian habis → 429", async () => {
  const kv = new MemoryKv();
  const env: Env = { APP_TOKEN: "rahasia", AI_DAILY_LIMIT: "0", AI_USAGE: kv };
  const res = await worker.fetch(post("/scan-receipt", "rahasia", { image_base64: "abc" }), env);
  assertEquals(res.status, 429);
});

Deno.test("alamat tak dikenal → 404", async () => {
  assertEquals((await worker.fetch(post("/telegram-webhook", "rahasia"), { APP_TOKEN: "rahasia" })).status, 404);
});
