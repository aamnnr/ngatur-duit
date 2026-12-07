# Duitku — Fitur AI & Online

Keputusan (opsi A): **tanpa database cloud**. Data hanya ada di HP, dengan backup otomatis harian ke folder pilihan. Satu-satunya layanan online adalah Worker AI di Cloudflare Workers (paket gratis, tidak di-pause saat jarang dipakai), di-deploy otomatis dari GitHub lewat dashboard.

Sebelumnya Duitku memakai Supabase (login, sinkron, Edge Functions) dan bot Telegram. Keduanya dihapus karena project Supabase gratis di-pause saat jarang dipakai, sehingga AI dan bot ikut mati.

| Layanan | Dipakai untuk | Paket |
|---|---|---|
| **Cloudflare Workers** | Perantara AI (asisten & scan struk), batas pemakaian harian di Workers KV | Free |
| **Gemini API** (Google AI Studio) | Membaca pesan dan foto struk menjadi JSON | Free tier |

## Arsitektur

```
 HP (Duitku)                                   Cloudflare (milikmu)          Google
┌───────────────────────────┐   token aplikasi ┌──────────────────────┐   kunci  ┌────────┐
│ Room: semua data, offline │                  │ Worker duitku-ai     │─────────►│ Gemini │
│ Asisten / Scan Struk ─────┼─────────────────►│  /ai-assistant       │          └────────┘
│                           │                  │  /scan-receipt       │
│ AutoBackup harian ────────┼──► folder pilihan│  KV: batas harian    │
│ (JSON, 14 file terakhir)  │   (HP / Drive)   └──────────────────────┘
└───────────────────────────┘
```

Prinsip:
- **Offline penuh**: semua fitur kecuali Asisten AI dan Scan Struk berjalan tanpa internet, termasuk ketik cepat, suara, dan auto-import notifikasi bank.
- **Rahasia tidak masuk APK**: `GEMINI_API_KEY` hanya ada sebagai Secret di Cloudflare. APK berisi alamat Worker dan token aplikasi, dan token itu hanya membuka kuota AI harian yang dibatasi.
- **Data milikmu**: tidak ada server yang menyimpan transaksimu. Salinannya hanya ada di folder backup yang kamu pilih.

## Pengganti bot Telegram (di dalam aplikasi)

| Dulu lewat bot | Sekarang |
|---|---|
| Kirim pesan "bakso 25rb gopay" | **Ketik cepat** di lembar tombol + (dibaca di HP, tanpa internet) |
| Kirim foto struk | **Bagikan ke Duitku** dari galeri/aplikasi chat → Scan Struk, atau Scan Struk langsung |
| Catat banyak sekaligus | **Asisten AI** |

## Setup

1. Deploy Worker: ikuti [worker/README.md](worker/README.md).
2. Isi `AI_BASE_URL` dan `AI_APP_TOKEN` di `local.properties`, lalu build ulang APK.
3. Di aplikasi: **Pengaturan → Backup otomatis harian → pilih folder**. Pilih folder Google Drive bila muncul di pemilih, supaya backup tetap aman walau HP hilang.

## Membersihkan layanan lama (opsional, oleh pemilik akun)

- Supabase: project boleh dihapus dari dashboard. Data transaksi tetap ada di HP.
- Bot Telegram: hapus lewat @BotFather (`/deletebot`) bila tidak dipakai lagi.
