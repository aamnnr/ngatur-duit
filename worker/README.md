# Worker AI Duitku

Perantara antara aplikasi dan Gemini untuk **Asisten AI** dan **Scan Struk**, berjalan di **Cloudflare Workers** (paket gratis). Tidak memakai database. Kunci Gemini hanya tersimpan sebagai *Secret* di Cloudflare, tidak pernah di repo atau APK.

| Endpoint | Fungsi |
|---|---|
| `POST /ai-assistant` | Pesan chat → draf transaksi atau jawaban analisa |
| `POST /scan-receipt` | Foto struk (base64) → merchant, barang, draf pengeluaran |
| `GET /health` | Cek Worker hidup (tanpa token) |

Setiap permintaan wajib membawa `Authorization: Bearer <APP_TOKEN>`. Kalaupun token bocor dari APK, yang bisa dipakai hanya kuota AI harian (`AI_DAILY_LIMIT`), bukan kunci Gemini.

| File | Isi |
|---|---|
| `wrangler.toml` | Nama Worker, file utama, KV `AI_USAGE`, variabel biasa |
| `src/` | Logika AI (rute, token, kuota, prompt Gemini, validasi draf) |
| `deploy.ts`, `deno.json` | Menjalankan dan menguji Worker di komputer dengan Deno (tidak dipakai saat deploy) |

## Variabel

| Nama | Di mana | Isi |
|---|---|---|
| `GEMINI_API_KEY` | Dashboard, tipe **Secret** | Kunci dari Google AI Studio |
| `APP_TOKEN` | Dashboard, tipe **Secret** | String acak buatanmu. Sama persis dengan `AI_APP_TOKEN` di aplikasi |
| `GEMINI_MODEL` | `wrangler.toml` | Bawaan `gemini-flash-latest` |
| `AI_DAILY_LIMIT` | `wrangler.toml` | Batas permintaan AI per hari, bawaan `50` |
| `APP_TIMEZONE` | `wrangler.toml` | Untuk menghitung "hari ini", bawaan `Asia/Jakarta` |

Variabel di `wrangler.toml` menimpa isian dashboard setiap kali deploy, jadi ubah di file itu lalu push. Secret di dashboard tidak tersentuh oleh deploy.

## Deploy lewat dashboard (tanpa Wrangler di komputer)

Cloudflare mengambil kode dari GitHub dan men-deploy sendiri setiap ada push ke `main`. Pastikan `worker/wrangler.toml` sudah ter-push sebelum mulai.

### 1. Buat token aplikasi

Jalankan di PowerShell, lalu simpan hasilnya (dipakai di langkah 4 dan di `local.properties`):

```powershell
$b = New-Object byte[] 24; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); -join ($b | ForEach-Object { $_.ToString('x2') })
```

### 2. Sambungkan repo

1. Masuk ke [dash.cloudflare.com](https://dash.cloudflare.com).
2. Buka **Workers & Pages** (di menu **Compute**), lalu **Create application**.
3. Pilih **Import a repository** / **Continue with GitHub**. Izinkan Cloudflare mengakses repo `ngatur-duit` saja.
4. Pilih repo `ngatur-duit`, lalu isi:
   - **Project name:** `duitku-ai` (harus sama dengan `name` di `wrangler.toml`)
   - **Build command:** kosongkan
   - **Deploy command:** `npx wrangler deploy` (bawaan)
   - Buka **Advanced settings** → **Root directory / Path:** `worker`
5. Klik **Create and deploy**, lalu tunggu build selesai (sekitar 1 menit). KV `AI_USAGE` dibuat otomatis.

### 3. Isi rahasia

1. Buka Worker `duitku-ai` → **Settings** → **Variables and Secrets** → **Add**.
2. Tambahkan dua entri dengan **Type: Secret**:
   - `GEMINI_API_KEY` = kunci Gemini (sebaiknya kunci baru)
   - `APP_TOKEN` = hasil langkah 1
3. Klik **Deploy** / **Save** supaya versi baru dengan rahasia itu aktif.

### 4. Cek

Alamat Worker ada di halaman Worker, bentuknya `https://duitku-ai.<subdomain-mu>.workers.dev`. Buka `<alamat>/health` di browser. Hasil yang benar:

```json
{"ok":true,"service":"duitku-ai"}
```

Bila build gagal, buka tab **Deployments** / **Builds** di Worker, lalu salin log errornya.

## Hubungkan ke aplikasi

Tambahkan ke `local.properties` di root project (tidak ikut git), lalu build ulang APK:

```
AI_BASE_URL=https://duitku-ai.<subdomain-mu>.workers.dev
AI_APP_TOKEN=<sama persis dengan APP_TOKEN>
```

Tanpa garis miring di akhir alamat. Bila `APP_TOKEN` diganti nanti, ganti juga di sini dan build ulang APK.

## Jalankan & uji di komputer (opsional)

Butuh [Deno 2](https://deno.com). Dari folder `worker/`:

```bash
deno task check   # cek tipe
deno task test    # 13 tes, tanpa memanggil Gemini
```

Menjalankan Worker lokal: buat `worker/.env` (diabaikan git) berisi `GEMINI_API_KEY=...` dan `APP_TOKEN=...`, lalu `deno task dev` (http://localhost:8000).
