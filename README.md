# Duitku

Aplikasi pencatat keuangan pribadi/usaha untuk Android, dibuat ulang dari nol dengan referensi fitur dari Catat-in. Kebutuhan produk lengkap ada di [PRD.md](PRD.md), rencana kerja di [PLAN.md](PLAN.md).

## Status
Semua fitur di [PRD.md](PRD.md) sudah dibuat dan terkompilasi; uji menyeluruh di HP masih berjalan.

- Pencatatan offline: transaksi, transfer, dompet (kartu dengan 4 digit akhir & institusi), kategori, multi-profil, riwayat, foto struk
- Analisa: Beranda, Insight, proyeksi, ekspor CSV/PDF
- Rencana (satu halaman): alokasi gaji bersih 50/30/20 dengan periode mengikuti tanggal gajian, batas bulanan, anggaran per kategori, target tabungan, tagihan rutin, kalkulator realita
- Otomatisasi: auto-import notifikasi bank/e-wallet, scan struk & asisten AI (Gemini lewat Cloudflare Worker), ketik cepat, Bagikan ke Duitku, Inbox, catat suara (beberapa transaksi sekaligus)
- Data & keamanan: semua data di HP (tanpa akun & database cloud), backup otomatis harian ke folder pilihan, PIN & sidik jari, backup/restore JSON
- Kenyamanan: perkenalan untuk pengguna baru, halaman Semua menu dengan pencarian, papan angka dengan hitungan, dua suasana tampilan (Ceria dan Tenang) dengan maskot Tupi dan ikon benda berwarna ([DESIGN.md](DESIGN.md)), widget saldo & widget pengeluaran (hari/minggu/bulan), pengingat malam, ringkasan mingguan/bulanan & tagihan, streak, peringatan anggaran, sembunyikan saldo

## Setup & build
Butuh JDK 17+ dan Android SDK (platform 36).

1. Buat `local.properties` di root project (file ini diabaikan git, jangan di-commit):
   ```
   sdk.dir=C\:/Android/sdk
   AI_BASE_URL=https://duitku-ai.akunmu.workers.dev
   AI_APP_TOKEN=...
   ```
   Dua baris terakhir opsional: tanpa itu aplikasi tetap jalan penuh, hanya Asisten AI yang belum aktif dan Scan Struk memakai pembaca di HP.
2. Build:
   ```bash
   ./gradlew assembleDebug
   ```
   APK: `app/build/outputs/apk/debug/app-debug.apk`.

Worker AI (Cloudflare, deploy lewat dashboard + GitHub) dan cara deploy-nya ada di [worker/README.md](worker/README.md); arsitektur online di [ONLINE.md](ONLINE.md). Kunci Gemini hanya disimpan sebagai Secret di Cloudflare, tidak pernah di repo atau APK.

## Struktur
```
app/src/main/java/com/aamnnr/duitku/
  data/local/        Room: entity, DAO, database, data bawaan
  data/backup/       backup manual & otomatis (JSON)
  data/remote/       klien Worker AI
  data/repository/   logika saldo, transfer, penyesuaian, profil
  domain/            model
  ui/                tema, komponen, navigasi, layar
worker/              Cloudflare Worker untuk AI (TypeScript)
```

## Catatan desain
- Nominal disimpan sebagai `Long` rupiah penuh.
- Saldo dompet dihitung dari transaksi (tidak disimpan), jadi selalu konsisten.
- Transfer = dua transaksi berpasangan (`linked_transfer_id`), penyesuaian saldo = `is_adjustment` (koreksi dengan konfirmasi dua langkah). Keduanya tidak masuk laporan pemasukan/pengeluaran.
- Hapus memakai soft delete (`is_deleted`) agar siap untuk sinkronisasi cloud nanti.
