// Variabel & secret Worker (diatur sebagai environment variables di platform hosting).

/** Penyimpanan KV minimal yang dipakai Worker (KV Cloudflare di produksi, Deno KV saat lokal). */
export interface Kv {
  get(key: string): Promise<string | null>;
  put(key: string, value: string, options?: { expirationTtl?: number }): Promise<void>;
}

export interface Env {
  /** Secret: kunci Gemini, tidak pernah ada di aplikasi. */
  GEMINI_API_KEY?: string;
  /** Secret: token yang dikirim aplikasi (BuildConfig.AI_APP_TOKEN). */
  APP_TOKEN?: string;
  GEMINI_MODEL?: string;
  APP_TIMEZONE?: string;
  /** Batas permintaan AI per hari (bawaan 50). */
  AI_DAILY_LIMIT?: string;
  /** KV untuk hitungan pemakaian harian; opsional. */
  AI_USAGE?: Kv;
}

let current: Env = {};

/** Dipanggil sekali per permintaan oleh index.ts. */
export function setEnv(e: Env): void {
  current = e;
}

export function env(): Env {
  return current;
}
