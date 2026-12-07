import { AppError } from "./http.ts";
import { env } from "./env.ts";

/** Bandingkan string tanpa bocor lewat waktu eksekusi. */
function sameSecret(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

/**
 * Hanya aplikasi Duitku milikmu yang boleh memakai Worker: ia mengirim `Authorization: Bearer <APP_TOKEN>`.
 * Token ini ada di APK; kalaupun bocor, yang bisa dipakai hanya kuota AI harian ([consumeAiQuota]),
 * sedangkan kunci Gemini tetap tersimpan di server.
 */
export function requireApp(req: Request): void {
  const expected = env().APP_TOKEN;
  if (!expected) throw new AppError("not_configured", "Server AI belum diatur (APP_TOKEN kosong).", 503);
  const got = (req.headers.get("Authorization") ?? "").replace(/^Bearer\s+/i, "");
  if (!got || !sameSecret(got, expected)) throw new AppError("unauthenticated", "Token aplikasi tidak cocok dengan server AI.", 401);
}

/** Batas pemakaian AI per hari (AI_DAILY_LIMIT, bawaan 50) untuk menjaga kuota gratis Gemini. */
export async function consumeAiQuota(): Promise<void> {
  const kv = env().AI_USAGE;
  if (!kv) return;
  const limit = Number(env().AI_DAILY_LIMIT ?? "50");
  const day = new Intl.DateTimeFormat("en-CA", { timeZone: env().APP_TIMEZONE ?? "Asia/Jakarta" }).format(new Date());
  const key = `usage:${day}`;
  const used = Number(await kv.get(key) ?? "0");
  if (used >= limit) {
    throw new AppError(
      "ai_daily_limit",
      `Jatah ${limit} permintaan AI hari ini sudah habis. Tersedia lagi besok; pencatatan manual tetap bisa dipakai.`,
      429,
    );
  }
  await kv.put(key, String(used + 1), { expirationTtl: 60 * 60 * 48 });
}
