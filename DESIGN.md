# DESIGN.md — Sistem Desain & Panduan UI/UX Duitku

**Diperbarui:** 31 Desember 2026 · **Versi:** 5.0 (menggantikan v4 "Permukaan tenang", yang kini menjadi suasana Tenang)
**Aplikasi:** Duitku (Android, offline-first) · package `com.aamnnr.duitku`
**Gaya UI:** Satu tata letak, dua suasana: **Ceria** (dongker & limau, bawaan) dan **Tenang** (netral). Permukaan pejal bergaris tipis; kaca buram hanya di bilah navigasi
**Karakter:** ramah, jujur, sedikit jenaka · **Dunia:** koin perak, struk, buku tabungan · **Ciri khas:** Koko dan keluarga benda berwajah
**Referensi:** `design_md.md` dari pemilik produk + layar Beranda di Google Stitch (project 13383866570321283954, screen ae62ecfd…).

---

## 1. Prinsip

1. **Catat dalam 3 ketukan.** Tombol `+` di tengah navigasi, area sentuh paling menonjol.
2. **Jelas sekali lihat.** Total saldo, pengeluaran bulan ini, dan saldo dompet terbaca tanpa scroll.
3. **Permukaan tenang.** Kartu pejal dengan garis tepi tipis, tanpa kilau dan bayangan. Yang menonjol hanya kartu dompet, grafik, dan Koko.
5. **Bergerak, tidak melompat.** Pindah tab memudar + membesar halus, buka layar meluncur dari kanan (layar lama bergeser sedikit), memuat memakai skeleton, bukan layar kosong. Yang memantul hanya Koko, karakter yang baru dipilih, dan ikon tab aktif di Ceria.
4. **Hierarki tegas.** Nominal besar, teks pendukung kecil abu-abu, warna konsisten: pemasukan hijau, pengeluaran terracotta, transfer biru slate.

---

## 2. Warna

### Suasana aplikasi
Pengaturan › Tampilan › **Suasana aplikasi**. Tata letak dan alur **harus sama** di kedua suasana; yang boleh berbeda hanya kolom di bawah ini. **Kurangi animasi** tetap pengaturan terpisah.

| | Ceria (bawaan) | Tenang |
|---|---|---|
| Kepala Beranda dan form | Dongker, lembar isi melengkung 24 dp | Menyatu dengan latar / hitam |
| Tombol `+` | Limau, ikon hitam | Hitam |
| Ikon kategori, target | Karakter berwarna dan berwajah | Ikon garis dalam kotak lembut |
| Tab aktif | Terisi dongker, berwajah | Terisi hitam, tanpa wajah |
| Kartu dompet | Warna dompet, digelapkan sampai teks putih terbaca (≥ 6,5:1) | Grafit |
| Koko | Mata mengikuti jari, pipi koral | Berkedip dan bernapas saja, pipi abu |
| Setelah menyimpan | Koin melompat 0,85 detik | Getar halus saja |

| Token Ceria | Terang | Gelap |
|---|---|---|
| `Dongker` (kepala layar) | `#12355B` | `#17395E` |
| `Limau` (**hanya** tombol `+` dan "Catat" di widget) | `#B9E769` | `#B9E769` |
| `primary` | `#12355B` | `#A9CBF0` |
| `background` | `#EFF3F7` | `#0B131D` |
| Kartu | `#FFFFFF` | `#16212E` |

Di kode: `LocalCheerful`, `HeroBg`, `OnHero`, `AddButtonBg` di `ui/theme/Theme.kt`. Warna pemasukan, pengeluaran, dan transfer sama di kedua suasana. Tabel berikut adalah palet Tenang.

Palet netral; warna hanya dipakai untuk makna (masuk/keluar/transfer/waspada), dan diredam.

### Mode terang (utama)
| Token | Hex | Pakai untuk |
|---|---|---|
| `background` | `#F2F2F5` | Latar polos |
| `surfaceContainerLowest` | `#FFFFFF` | Kartu, tombol bulat |
| `Hairline` | `onSurface` @ 8% | Garis tepi 1 dp |
| Kaca navigasi | putih @ 55% + blur 24 dp (92% di Android < 12) | Hanya bilah navigasi |
| `primary` | `#1C1C1E` | Tombol utama, tombol `+`, ikon aktif |
| `secondary` | `#48484A` | Aksen sekunder |
| `textSecondary` | `#66666B` | Caption, label (kontras ≥ 4,5:1) |
| `income` / `expense` / `transfer` | `#2B7450` / `#B83E34` / `#5A6B7D` | Makna nominal |
| `warn` | `#8A5A0C` | Status "Mulai waspada" |

### Mode gelap
| Token | Hex |
|---|---|
| `background` | `#0A0A0B` |
| Kartu | `#1C1C1E`, garis tepi putih 8% |
| `primary` (aksi) | `#F5F5F7`, teks di atasnya hitam |
| `textSecondary` | `#B4B4B9` |
| `income` / `expense` / `transfer` / `warn` | `#7ED3A0` / `#FF8A80` / `#A7B6C8` / `#F5C26B` |

Di Tenang, ikon kategori di daftar transaksi memakai abu netral (bukan warna kategori). Warna kategori tetap dipakai di grafik Insight agar irisan bisa dibedakan.

**Kartu dompet (Tenang):** grafit pejal `#2E2E31 → #1C1C1E` dengan koin Koko timbul di sisi kanan (gerigi tepi, cincin dalam, mata, senyum). Tidak meniru atribut kartu bank (chip, contactless, logo jaringan).

---

## 3. Tipografi
Font **Plus Jakarta Sans** (variable font, dibundel di `res/font`, lisensi OFL).

| Gaya | Ukuran / berat | Contoh |
|---|---|---|
| Display saldo | 30 sp / SemiBold | `Rp 15.245.000` |
| Judul layar & kartu | 15–22 sp / Medium | "Riwayat transaksi" |
| Body / item | 14–16 sp / Regular–Medium | Nama transaksi |
| Caption | 11–12 sp / Regular | "Terakhir disinkron 1 menit lalu" |

Bobot paling tebal SemiBold (600). Angka memakai `tnum` agar selebar sama. Kapital hanya di awal kalimat; tidak ada label serba kapital, tanda seru, atau badge hiasan.

**Jarak:** kelipatan 4 dp. Padding kartu 16, tepi layar 16. **Radius:** kontrol 8–12, kartu 16, kartu dompet 20, dialog 24.

---

## 4. Navigasi

Bottom bar **pill kaca buram** (melayang 16 dp dari tepi, sudut penuh). Konten mengalir di belakangnya dan ikut terblur (Haze; di Android < 12 memakai kaca pekat). **Kapsul penanda** meluncur ke tab aktif. Tombol `+` bulat (limau di Ceria, hitam di Tenang) menonjol di tengah dan ikonnya menjadi × saat lembar opsi terbuka.

| Posisi | Tab | Isi |
|---|---|---|
| 1 | **Beranda** | Nama + periode berjalan, total saldo (bisa disembunyikan), kartu dompet, progres pengeluaran bulan ini, aksi cepat, riwayat |
| 2 | **Dompet** | Slider kartu dompet, 4 aksi bulat (Sesuaikan, Anggaran, Detail, Transfer), progres bulanan, transaksi per dompet, tambah dompet |
| 3 | **+** | Ketuk: lembar opsi (Manual, Scan Struk, Asisten AI, Suara). Tahan: langsung form pengeluaran |
| 4 | **Insight** | Tren, rincian kategori, catatan otomatis, riwayat lengkap, ekspor |
| 5 | **Rencana** | Anggaran, tabungan, tagihan, kalkulator realita |

**Profil & Pengaturan** (backup otomatis, keandalan notifikasi, kategori, profil keuangan, nama, batas bulanan, tema, otomatisasi, keamanan) dibuka dari **avatar** di kiri atas Beranda. Inbox dibuka dari **lonceng** di kanan atas.

> Keputusan: layar referensi memuat app bar "Beranda" *dan* baris sapaan dengan lonceng kedua. Di Duitku dipakai **satu** header (avatar + periode + lonceng) agar tidak ada dua lonceng dan ruang atas tidak terbuang.

---

## 5. Komponen kunci

### Header Beranda
- Avatar inisial + nama pengguna (kecil) dan periode berjalan, mis. "Desember 2026", sebagai judul.
- Lonceng (tombol bulat) dengan **titik merah** bila ada draf di Inbox.

### Ringkasan saldo
- Label "Total saldo aktif".
- Nominal 30 sp dengan animasi count-up; tombol **mata** menyembunyikan **hanya total saldo dan saldo dompet** (`Rp ••••••`, berganti dengan geser + pudar). Tombol mata juga ada di header tab Dompet. Nominal lain (pengeluaran, transaksi, anggaran) tetap tampil.
- Status backup hanya muncul sekali, sebagai caption: "Backup terakhir …", "Hanya di HP ini · backup otomatis belum aktif", atau merah bila gagal.

### Kartu dompet
- Lihat bagian Warna; sudut 20 dp, tinggi 200 dp.
- Isi: nama dompet, institusi (mis. "BCA Digital · Utama"), "Saldo tersedia", nominal, nama pengguna, dan `•••• 2038` (4 digit akhir rekening, opsional).
- Bisa digeser (pager) bila dompet lebih dari satu.

### Kartu progres bulanan
- "Pengeluaran bulan ini", lalu `Rp 8.545.000 dari Rp 15.000.000`, progress bar membulat.
- Status: hijau "Terkontrol rapi" (< 75%), kuning tua "Mulai waspada" (75–99%), merah "Melewati batas" (≥ 100%). Tanpa batas: ajakan "Atur batas bulanan".

### Koko (maskot interaktif)
- Koin perak kecil berwajah, digambar dengan Canvas (tanpa aset). Bernapas, berkedip acak, sesekali melirik.
- Ketuk: melompat dengan pegas + goyang + getar halus, lalu gelembung bicara berganti ke tips berikutnya.
- Ekspresi mengikuti kondisi: senang (< 75% batas), cemas (75–99%), sedih (≥ 100%), tenang (belum ada batas), tidur dengan "z" melayang (pukul 23.00–05.00).
- Berdiri di kepala Beranda dengan gelembung bicara, di form catat, dan di setiap status kosong. Saat saldo disembunyikan, Koko menutup mata.
- Menyentuh layar tidak mengubah apa pun selain arah mata; gulir dan ketuk tetap biasa.

### Keluarga karakter
- Benda sehari-hari dengan wajah yang sama: mata oval, senyum, pipi koral. Digambar lewat kode di kanvas 64×64 (`ui/components/Characters.kt`), kuncinya sama dengan `AppIcons`. Ikon baru **wajib** punya karakter (dijaga `CharactersTest`).
- Ekspresi target tabungan: tidur (< 5%), tenang (< 40%), senang (< 80%), tertawa (≥ 80%).
- Form catat: Koko menyambut, karakter kategori menggantikannya saat dipilih, lalu koin Koko melompat setelah tersimpan.

### Kartu kebiasaan mencatat
Tujuh koin untuk tujuh hari terakhir di Beranda. Hari ini yang masih kosong belum memutus hitungan; teksnya mengajak, tidak menegur.

### Aksi cepat
Grid 2×2 kartu: ikon abu dalam kotak lembut + judul + subjudul abu. Default: Transfer, Scan struk, Tagihan, Insight.

### Riwayat transaksi
- Dikelompokkan per hari ("Hari ini, 20 Okt 2026") dengan total net hari itu di kanan.
- Tiap item = kartu: ikon kategori dalam kotak lembut, nama (catatan atau kategori), "Kategori • 13:00", dan nominal berwarna. Tidak ada label status; tanda dan warna sudah cukup.
- Geser kiri = hapus + snackbar "Transaksi dihapus — Urungkan" (4 detik); geser kanan = ubah.

### Kartu & tombol
- `cardSurface`: pejal, radius 16 dp, garis tepi 1 dp, tanpa bayangan. `cardClickable` = kartu + mengecil ke 0,98 saat ditekan.
- Tombol bulat 44 dp (lonceng, mata, aksi dompet): mengecil ke 0,96 saat ditekan.
- Tombol utama: hitam penuh (putih di mode gelap), radius 12 dp, tinggi 52 dp.

---

## 6. Gerak & mikro-interaksi
1. **Transisi layar:** pindah tab = pudar + skala 0,97 → 1 (320 ms). Buka layar = meluncur dari kanan dengan kurva `EmphasizedEasing` (0,2, 0, 0, 1; 380 ms) sementara layar lama bergeser ¼ dan meredup; kembali = kebalikannya.
2. **Pegas:** semua elemen memakai pegas tanpa pantulan (redaman 1). Pengecualian: Koko, karakter yang baru dipilih, dan ikon tab aktif di Ceria.
3. **Skeleton:** Beranda, Dompet, Insight, Rencana, dan Riwayat menampilkan kerangka berkilau yang meniru bentuk kontennya selama data pertama dimuat, lalu memudar ke konten (320 ms).
4. **Haptic** saat menyimpan, menggeser item, berpindah tab, menekan/menahan `+`, dan mengetuk Koko.
5. **Count-up** angka saldo & pengeluaran saat layar pertama dimuat dan saat berubah.
6. **Daftar hidup:** item transaksi yang ditambah/dihapus bergeser dan memudar (`animateItem`); kartu kalkulator membuka/menutup dengan animasi tinggi.
7. **Snackbar** hapus 4 detik dengan Urungkan, muncul di atas bilah navigasi; tidak ada dialog konfirmasi kecuali hapus dompet/profil dan keluar akun.

---

## 7. Ikon aplikasi
Logo **v5 "Koko dan limau"**: koin perak Koko (gradasi `#FFFFFF → #DDE1E6 → #A9B1BA`, pipi `#EE9A86`, mata & senyum `#1C1C1E`) di depan koin limau `#B9E769`, di atas gradasi dongker `#1F4C7C → #0C2743`. Layar pembuka Android 12+ memakai latar dongker yang sama. Ikonnya tidak berubah saat suasana diganti.

| Berkas | Isi |
|---|---|
| `branding/duitku-icon.svg` | Master vektor (108×108, area aman lingkaran r=33) |
| `res/drawable/ic_launcher_background.xml` | Latar gradasi dongker ikon adaptif |
| `res/drawable/ic_launcher_foreground.xml` | Koin Koko dan koin limau (koordinat sama dengan master, diskalakan 77%) |
| `res/drawable/ic_launcher_monochrome.xml` | Versi satu warna Android 13+ (koin penuh, mata & senyum dilubangi) |
| `branding/concepts/` | Konsep Ceria/Tenang (`ceria-tenang.html`), konsep logo v4, dan pratinjau mask launcher |
| `branding/archive/` | Logo lama (v1 dompet, v2 uang & koin, v3 dompet karamel, v4 Koko hitam) |
