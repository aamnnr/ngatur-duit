import { assertEquals } from "jsr:@std/assert@1";
import { createHandler, denoKvStore } from "./deploy.ts";

const post = (path: string, token: string, body: unknown) =>
  new Request(`https://duitku-ai.example.workers.dev${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
    body: JSON.stringify(body),
  });

Deno.test("env dibaca dari environment variables", async () => {
  Deno.env.set("APP_TOKEN", "rahasia-uji");
  const handler = createHandler();
  assertEquals((await handler(post("/ai-assistant", "salah", { message: "x" }))).status, 401);
  // Token benar, pesan kosong → 400 (tidak sampai memanggil Gemini).
  assertEquals((await handler(post("/ai-assistant", "rahasia-uji", { message: " " }))).status, 400);
  Deno.env.delete("APP_TOKEN");
});

Deno.test("batas harian tersimpan di Deno KV", async () => {
  const kv = await Deno.openKv(":memory:");
  try {
    Deno.env.set("APP_TOKEN", "rahasia-uji");
    Deno.env.set("AI_DAILY_LIMIT", "1");
    const store = denoKvStore(kv);
    const handler = createHandler(store);
    // Isi jatah hari ini sampai penuh, lalu permintaan berikutnya harus ditolak 429.
    await store.put(`usage:${new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Jakarta" }).format(new Date())}`, "1");
    const res = await handler(post("/scan-receipt", "rahasia-uji", { image_base64: "abc" }));
    assertEquals(res.status, 429);
  } finally {
    Deno.env.delete("APP_TOKEN");
    Deno.env.delete("AI_DAILY_LIMIT");
    kv.close();
  }
});
