# Worker AI Duitku

Perantara antara aplikasi dan Gemini untuk **Asisten AI** dan **Scan Struk**, di-hosting di **Deno Deploy** (gratis). Tidak memakai database. Kunci Gemini hanya tersimpan sebagai *environment variable* di Deno Deploy, tidak pernah di APK.

| Endpoint | Fungsi |
|---|---|
| `POST /ai-assistant` | Pesan chat → draf transaksi atau jawaban analisa |
| `POST /scan-receipt` | Foto struk (base64) → merchant, barang, draf pengeluaran |
| `GET /health` | Cek Worker hidup (tanpa token) |

Setiap permintaan wajib membawa `Authorization: Bearer <APP_TOKEN>`. Kalaupun token bocor dari APK, yang bisa dipakai hanya kuota AI harian (`AI_DAILY_LIMIT`), bukan kunci Gemini.

| File | Isi |
|---|---|
| `deploy.ts` | Titik masuk Deno Deploy: membaca env, membuka Deno KV, menjalankan `Deno.serve` |
| `src/` | Logika AI (rute, token, kuota, prompt Gemini, validasi draf) |
| `deno.json` | Task `dev`, `check`, `test` |

## Variabel

| Nama | Wajib | Isi |
|---|---|---|
| `GEMINI_API_KEY` | ya | Kunci dari Google AI Studio |
| `APP_TOKEN` | ya | String acak buatanmu, mis. hasil `openssl rand -hex 24`. Sama persis dengan `AI_APP_TOKEN` di aplikasi |
| `GEMINI_MODEL` | tidak | Bawaan `gemini-flash-latest` |
| `AI_DAILY_LIMIT` | tidak | Batas permintaan AI per hari, bawaan `50` |
| `APP_TIMEZONE` | tidak | Untuk menghitung "hari ini", bawaan `Asia/Jakarta` |

Batas harian disimpan di **Deno KV**. Bila KV belum aktif, Worker tetap jalan, hanya tanpa batas harian (muncul peringatan di log).

## Deploy ke Deno Deploy

Deno Deploy mengambil kode langsung dari repo GitHub, jadi push repo ini dulu.

1. Buka [console.deno.com](https://console.deno.com) dan masuk dengan akun GitHub.
2. Buat app baru, lalu pilih repo Duitku dari GitHub (izinkan Deno mengakses repo itu bila diminta).
3. Atur build:
   - **App directory / root:** `worker`
   - **Entrypoint:** `deploy.ts`
   - Perintah install/build: kosongkan (tidak perlu).
4. Di pengaturan app, bagian **Environment variables**, isi `GEMINI_API_KEY` dan `APP_TOKEN` (tandai sebagai secret bila ada pilihannya). Variabel opsional boleh dilewati.
5. Di bagian **Databases / KV**, buat database Deno KV dan hubungkan ke app ini, supaya batas harian aktif.
6. Deploy. Setelah selesai, kamu mendapat alamat seperti `https://duitku-ai.<nama-org>.deno.net`.
7. Cek: buka `<alamat>/health` di browser. Hasil yang benar: `{"ok":true,"service":"duitku-ai"}`.

Setiap push ke branch utama akan men-deploy ulang otomatis. Nama menu di dashboard bisa sedikit berbeda dari panduan ini, tapi isiannya sama.

Mengganti kunci Gemini atau token cukup lewat Environment variables di dashboard, lalu deploy ulang. Bila `APP_TOKEN` diganti, isi juga `AI_APP_TOKEN` yang baru di aplikasi dan build ulang APK.

## Hubungkan ke aplikasi

Tambahkan ke `local.properties` di root project (tidak ikut git), lalu build ulang APK:

```
AI_BASE_URL=https://duitku-ai.<nama-org>.deno.net
AI_APP_TOKEN=<sama persis dengan APP_TOKEN>
```

Tanpa garis miring di akhir alamat.

## Jalankan & uji di komputer

Butuh [Deno 2](https://deno.com). Dari folder `worker/`:

```bash
deno task check   # cek tipe
deno task test    # 13 tes, tanpa memanggil Gemini
```

Menjalankan Worker lokal: buat `worker/.env` (sudah diabaikan git) berisi `GEMINI_API_KEY=...` dan `APP_TOKEN=...`, lalu:

```bash
deno task dev     # http://localhost:8000
```
