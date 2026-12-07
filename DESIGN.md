# DESIGN.md — Sistem Desain & Panduan UI/UX Duitku

**Diperbarui:** 24 Oktober 2026 · **Versi:** 3.0 (menggantikan v2 "soft neumorphism kopi")
**Aplikasi:** Duitku (Android, offline-first) · package `com.aamnnr.duitku`
**Gaya UI:** Liquid Glass netral (hitam/putih/abu, kaca buram ala iOS) / Minimalist Financial App
**Referensi:** `design_md.md` dari pemilik produk + layar Beranda di Google Stitch (project 13383866570321283954, screen ae62ecfd…).

---

## 1. Prinsip

1. **Catat dalam 3 ketukan.** Tombol `+` di tengah navigasi, area sentuh paling menonjol.
2. **Jelas sekali lihat.** Total saldo, pengeluaran bulan ini, dan saldo dompet terbaca tanpa scroll.
3. **Kaca & taktil.** Kartu kaca tembus pandang di atas latar ambient berkabut, tepi bercahaya, sudut 16–26 dp. Semua yang bisa diketuk memantul (pegas) saat ditekan.
5. **Bergerak, tidak melompat.** Pindah tab memudar + membesar halus, buka layar meluncur dari kanan (layar lama bergeser sedikit), memuat memakai skeleton, bukan layar kosong.
4. **Hierarki tegas.** Nominal besar dan tebal, teks pendukung kecil abu-abu, warna konsisten: pemasukan hijau, pengeluaran terracotta, transfer biru slate.

---

## 2. Warna

Palet netral; warna hanya dipakai untuk makna (masuk/keluar/transfer/waspada), dan diredam.

### Mode terang (utama)
| Token | Hex | Pakai untuk |
|---|---|---|
| `background` | `#F2F2F5` | Dasar latar ambient |
| Gumpalan ambient | `#FFFFFF`, `#D9D9DF`, `#E9E9EE` | Cahaya lembut yang bergerak pelan di latar |
| Kaca kartu | putih @ 72% + kilau atas putih @ 45% | Kartu, tombol bulat |
| Kaca pekat | putih @ 86–92% | Bilah navigasi (dengan blur 24 dp di Android 12+) |
| Tepi kaca | gradasi putih → putih 40% → hitam 10% | Garis tepi 1 dp |
| `primary` | `#1C1C1E` | Tombol utama, tombol `+`, ikon aktif |
| `secondary` | `#48484A` | Aksen sekunder |
| `textSecondary` | `#8E8E93` | Caption, label |
| `income` / `expense` / `transfer` | `#2F7D57` / `#C2453A` / `#5A6B7D` | Makna nominal |
| `warn` | `#B7791F` | Status "Mulai waspada" |

### Mode gelap
| Token | Hex |
|---|---|
| `background` | `#0A0A0B`, gumpalan `#2C2C30` / `#1A1A1D` / `#232326` |
| Kaca kartu | putih @ 7%, tepi putih 22% → 4% |
| `primary` (aksi) | `#F5F5F7`, teks di atasnya hitam |
| `textSecondary` | `#9E9EA3` |
| `income` / `expense` / `transfer` / `warn` | `#7ED3A0` / `#FF8A80` / `#A7B6C8` / `#F5C26B` |

Ikon kategori di daftar transaksi memakai abu netral (bukan warna kategori). Warna kategori tetap dipakai di grafik Insight agar irisan bisa dibedakan.

**Kartu dompet:** kaca hitam `#48484A → #1C1C1E → #050505` dengan pita kilau diagonal, cahaya di pojok kiri atas, chip perak, dan dua lingkaran putih transparan.

---

## 3. Tipografi
Font **Plus Jakarta Sans** (variable font, dibundel di `res/font`, lisensi OFL).

| Gaya | Ukuran / berat | Contoh |
|---|---|---|
| Display saldo | 30 sp / Bold | `Rp 15.245.000` |
| Judul layar & kartu | 18–20 sp / SemiBold | "Riwayat Transaksi" |
| Body / item | 14–16 sp / Medium | Nama transaksi |
| Caption | 11–12 sp / Regular | "Terakhir disinkron 1 menit lalu" |
| Label kapital | 12 sp / SemiBold, spasi 1 | "TOTAL SALDO AKTIF" |

---

## 4. Navigasi

Bottom bar **pill kaca buram** (melayang 16 dp dari tepi, sudut penuh). Konten mengalir di belakangnya dan ikut terblur (Haze; di Android < 12 memakai kaca pekat). **Kapsul penanda** meluncur dengan pegas ke tab aktif, ikon aktif sedikit membesar. Tombol `+` bulat hitam menonjol di tengah dan berputar 45° saat lembar opsi terbuka.

| Posisi | Tab | Isi |
|---|---|---|
| 1 | **Beranda** | Sapaan, total saldo (bisa disembunyikan), kartu dompet, progres pengeluaran bulan ini, aksi cepat, riwayat |
| 2 | **Dompet** | Slider kartu dompet, 4 aksi bulat (Sesuaikan, Anggaran, Detail, Transfer), progres bulanan, transaksi per dompet, tambah dompet |
| 3 | **+** | Ketuk: lembar opsi (Manual, Scan Struk, Asisten AI, Suara). Tahan: langsung form pengeluaran |
| 4 | **Insight** | Tren, rincian kategori, catatan otomatis, riwayat lengkap, ekspor |
| 5 | **Rencana** | Anggaran, tabungan, tagihan, kalkulator realita |

**Profil & Pengaturan** (backup otomatis, keandalan notifikasi, kategori, profil keuangan, nama, batas bulanan, tema, otomatisasi, keamanan) dibuka dari **avatar** di kiri atas Beranda. Inbox dibuka dari **lonceng** di kanan atas.

> Keputusan: layar referensi memuat app bar "Beranda" *dan* baris sapaan dengan lonceng kedua. Di Duitku dipakai **satu** header (avatar + sapaan + lonceng) agar tidak ada dua lonceng dan ruang atas tidak terbuang.

---

## 5. Komponen kunci

### Header Beranda
- Avatar inisial (lingkaran, titik hijau = tersinkron) + "Selamat Pagi/Siang/Sore/Malam," + nama pengguna.
- Lonceng (tombol bulat kaca) dengan **titik merah** bila ada draf di Inbox.

### Ringkasan saldo
- Label kapital "TOTAL SALDO AKTIF" + chip status sinkron (hijau "Sinkron", abu "Offline", karamel "Menyinkron").
- Nominal 30 sp bold dengan animasi count-up; tombol **mata** menyembunyikan **hanya total saldo dan saldo dompet** (`Rp ••••••`, berganti dengan geser + pudar). Tombol mata juga ada di header tab Dompet. Nominal lain (pengeluaran, transaksi, anggaran) tetap tampil.
- Caption "Terakhir disinkron X menit lalu" (atau "Data tersimpan di HP ini" bila belum masuk akun).

### Kartu dompet (kaca hitam)
- Lihat bagian Warna; sudut 26 dp, chip "OFFLINE READY", memantul saat ditekan.
- Isi: nama dompet, "Saldo Tersedia", nominal, `•••• 2038` (4 digit akhir rekening, opsional), "NAMA PEMILIK" + nama pengguna, institusi (mis. "BCA Digital") di kanan bawah.
- Bisa digeser (pager) bila dompet lebih dari satu.

### Kartu progres bulanan
- "Pengeluaran Bulan Ini" + `Rp 8.545.000 / 15jt`, progress bar membulat.
- Status: hijau "Terkontrol rapi" (< 75%), kuning redup "Mulai waspada" (75–99%), merah "Melewati batas" (≥ 100%). Tanpa batas: ajakan "Atur batas bulanan".

### Koko (maskot interaktif)
- Koin perak kecil berwajah, digambar dengan Canvas (tanpa aset). Bernapas, berkedip acak, sesekali melirik.
- Ketuk: melompat dengan pegas + goyang + getar halus, lalu gelembung bicara berganti ke tips berikutnya.
- Ekspresi mengikuti kondisi: senang (< 75% batas), cemas (75–99%), sedih (≥ 100%), tenang (belum ada batas), tidur dengan "z" melayang (pukul 23.00–05.00).
- Muncul sebagai kartu di Beranda (di bawah progres bulanan) dan di setiap status kosong.

### Aksi cepat
Grid 2×2 kartu kaca: ikon abu dalam kotak lembut + judul + subjudul abu. Default: Transfer, Scan Struk (badge AI), Tagihan, Insight.

### Riwayat transaksi
- Dikelompokkan per hari ("Hari ini, 20 Okt 2026") dengan total net hari itu di kanan.
- Tiap item = kartu kaca: ikon kategori dalam kotak lembut, nama (catatan atau kategori), "Kategori • 13:00", nominal berwarna, label kecil status di bawah nominal (Diterima / Selesai / Dipindah / Penyesuaian).
- Geser kiri = hapus + snackbar "Transaksi dihapus — Urungkan" (4 detik); geser kanan = ubah.

### Kartu & tombol
- `glassSurface`: kaca tembus pandang, radius 20 dp, tepi bercahaya 1 dp, bayangan 6 dp sangat tipis. `glassClickable` = kaca + efek tekan memantul (skala 0,96–0,98).
- Tombol bulat 44 dp (lonceng, mata, aksi dompet): kaca, mengecil ke 0,9 saat ditekan.
- Tombol utama: hitam penuh (putih di mode gelap), radius 16 dp, tinggi 52 dp.

---

## 6. Gerak & mikro-interaksi
1. **Transisi layar:** pindah tab = pudar + skala 0,97 → 1 (320 ms). Buka layar = meluncur dari kanan dengan kurva `EmphasizedEasing` (0,2, 0, 0, 1; 380 ms) sementara layar lama bergeser ¼ dan meredup; kembali = kebalikannya.
2. **Pegas:** tombol, kartu, kapsul tab, tombol `+`, dan Koko memakai pegas (redaman 0,6) agar tidak terasa patah.
3. **Skeleton:** Beranda, Dompet, Insight, Rencana, dan Riwayat menampilkan kerangka berkilau yang meniru bentuk kontennya selama data pertama dimuat, lalu memudar ke konten (320 ms).
4. **Haptic** saat menyimpan, menggeser item, berpindah tab, menekan/menahan `+`, dan mengetuk Koko.
5. **Count-up** angka saldo & pengeluaran saat layar pertama dimuat dan saat berubah.
6. **Daftar hidup:** item transaksi yang ditambah/dihapus bergeser dan memudar (`animateItem`); kartu kalkulator membuka/menutup dengan animasi tinggi.
7. **Snackbar** hapus 4 detik dengan Urungkan, muncul di atas bilah navigasi; tidak ada dialog konfirmasi kecuali hapus dompet/profil dan keluar akun.

---

## 7. Ikon aplikasi
Logo **v4 "Koko"**: maskot Duitku sebagai ikon, yaitu koin perak tersenyum (gradasi `#FFFFFF → #C7C7CC → #8E8E93`, tepi `#8E8E93`, cincin dalam, kilau kiri atas, mata & senyum `#1C1C1E`) dengan bayangan lantai, di atas latar gradasi grafit `#3A3A3C → #0B0B0C` dan cahaya lembut di kiri atas. Selaras dengan palet netral liquid glass dan dengan Koko di dalam aplikasi.

| Berkas | Isi |
|---|---|
| `branding/duitku-icon.svg` | Master vektor (108×108, area aman lingkaran r=33) |
| `res/drawable/ic_launcher_background.xml` | Latar gradasi grafit ikon adaptif |
| `res/drawable/ic_launcher_foreground.xml` | Koin Koko (koordinat sama dengan master, diskalakan 84%) |
| `res/drawable/ic_launcher_monochrome.xml` | Versi satu warna Android 13+ (koin penuh, mata & senyum dilubangi) |
| `branding/concepts/` | Lembar konsep v4 dan pratinjau mask launcher |
| `branding/archive/` | Logo lama (v1 dompet, v2 uang & koin, v3 dompet karamel) |
