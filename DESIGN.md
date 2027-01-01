# DESIGN.md — Sistem Desain & Panduan UI/UX Duitku

**Diperbarui:** 1 Januari 2027 · **Versi:** 6.0 "Langit pagi" (menggantikan palet dongker & limau v5; suasana Tenang tetap)
**Aplikasi:** Duitku (Android, offline-first) · package `com.aamnnr.duitku`
**Gaya UI:** Satu tata letak, dua suasana: **Ceria** (langit pagi dengan kartu pastel, bawaan) dan **Tenang** (netral). Permukaan pejal bergaris tipis; kaca buram hanya di bilah navigasi
**Karakter:** ramah, jujur, sedikit jenaka · **Dunia:** langit pagi, koin perak, struk · **Ciri khas:** Tupi si tupai, koin Koko, dan keluarga benda berwajah
**Referensi:** `design_md.md` dari pemilik produk + layar Beranda di Google Stitch (project 13383866570321283954, screen ae62ecfd…).

---

## 1. Prinsip

1. **Catat dalam 3 ketukan.** Tombol `+` di tengah navigasi, area sentuh paling menonjol.
2. **Jelas sekali lihat.** Total saldo, pengeluaran bulan ini, dan saldo dompet terbaca tanpa scroll.
3. **Permukaan tenang.** Kartu pejal dengan garis tepi tipis, tanpa kilau dan bayangan. Di Ceria kartu ringkasan memakai nada pastel; baris daftar tetap putih. Yang menonjol hanya kartu dompet, grafik, dan Tupi.
5. **Bergerak, tidak melompat.** Pindah tab memudar + membesar halus, buka layar meluncur dari kanan (layar lama bergeser sedikit), memuat memakai skeleton, bukan layar kosong. Yang memantul hanya Tupi, karakter yang baru dipilih, dan ikon tab aktif di Ceria.
4. **Hierarki tegas.** Nominal besar, teks pendukung kecil abu-abu, warna konsisten: pemasukan hijau, pengeluaran terracotta, transfer biru slate.

---

## 2. Warna

### Suasana aplikasi
Pengaturan › Tampilan › **Suasana aplikasi**. Tata letak dan alur **harus sama** di kedua suasana; yang boleh berbeda hanya kolom di bawah ini. **Kurangi animasi** tetap pengaturan terpisah.

| | Ceria (bawaan) | Tenang |
|---|---|---|
| Kepala Beranda, form, suara, scan, Inbox, menu | Langit dengan teks dongker, lembar isi melengkung 24 dp | Menyatu dengan latar / hitam |
| Tombol `+` | Limau, ikon hitam | Hitam |
| Ikon kategori, target | Karakter berwarna dan berwajah | Ikon garis dalam kotak lembut |
| Tab aktif | Terisi dongker, berwajah | Terisi hitam, tanpa wajah |
| Kartu dompet | Warna dompet, digelapkan sampai teks putih terbaca (≥ 6,5:1) | Grafit |
| Kartu ringkasan | Pastel: biru, persik, mint, lemon, lavender, aqua | Permukaan biasa |
| Tupi | Bergerak berpegas, mata mengikuti jari, memegang kategori | Diam, warnanya diredam, hanya ekspresi yang berganti |
| Setelah menyimpan | Kartu kecil di atas, Tupi menangkap koin (1,9 detik) | Getar halus saja |
| Target tercapai, utang lunas | Satu layar penuh dengan hujan koin sekali jalan | Pemberitahuan biasa |

| Token Ceria | Terang | Gelap |
|---|---|---|
| `HeaderBg` (kepala layar) | `Langit` `#A6DCFA` | `#17395E` |
| `OnHeader` / `OnHeaderMuted` | `#12304F` / `#2C4A66` | `#F5F5F7` / 74% |
| `Limau` (**hanya** tombol `+`) | `#B9E769` | `#B9E769` |
| `primary` | `#12355B` | `#A9CBF0` |
| `background` | `#FFFFFF` | `#0B131D` |
| Kartu | `#FFFFFF` + garis tepi | `#16212E` |
| Pastel BLUE / PEACH / MINT | `#DCE8FB` / `#FBE1DB` / `#DDF3E4` | `#1C2F4A` / `#3D2A28` / `#1E3829` |
| Pastel LEMON / LAVENDER / AQUA | `#FDEFCB` / `#E8DFF8` / `#D2EEF1` | `#3A321C` / `#2E2944` / `#1A373B` |
| `income` / `expense` | `#24663F` / `#A8352B` | `#7ED3A0` / `#FF8A80` |

Nada pastel tetap per bagian: biru = mencatat dan batas, mint = tabungan dan arus dompet, persik = kebutuhan dan utang, lavender = keinginan, lemon = kebiasaan dan kalkulator, aqua = piutang. Hijau dan merah di Ceria sedikit lebih gelap supaya terbaca di atas pastel.

Di kode: `LocalCheerful`, `HeroBg`, `OnHero`, `AddButtonBg`, `pastel(Tone.X)` di `ui/theme/Theme.kt`; kartu memakai `cardSurface(tone = …)`. Tabel berikut adalah palet Tenang.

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
| 1 | **Beranda** | Nama + periode berjalan, kepala yang digeser (saldo, sisa aman, target terdekat), pintasan, progres pengeluaran bulan ini, kebiasaan mencatat, riwayat |
| 2 | **Dompet** | Slider kartu dompet, 4 aksi bulat (Sesuaikan, Anggaran, Detail, Transfer), progres bulanan, transaksi per dompet, tambah dompet |
| 3 | **+** | Ketuk: lembar opsi (Manual, Scan Struk, Asisten AI, Suara). Tahan: langsung form pengeluaran |
| 4 | **Insight** | Tren, rincian kategori, catatan otomatis, riwayat lengkap, ekspor |
| 5 | **Rencana** | Anggaran, tabungan, tagihan, kalkulator realita |

**Profil & Pengaturan** (backup otomatis, keandalan notifikasi, kategori, profil keuangan, nama, batas bulanan, tema, otomatisasi, keamanan) dibuka dari **avatar** di kiri atas Beranda. Inbox dibuka dari **lonceng** di kanan atas.

**Semua menu** (pintasan keempat di Beranda) memuat 27 fitur dalam empat kelompok dan bisa dicari dengan kata sehari-hari ("hutang", "pin"). Fitur di dalam tab Rencana, Beranda, atau Pengaturan langsung digulir ke bagiannya lewat `menuFocus`. Fitur baru **wajib** ditambahkan ke `MenuItem`.

> Keputusan: layar referensi memuat app bar "Beranda" *dan* baris sapaan dengan lonceng kedua. Di Duitku dipakai **satu** header (avatar + periode + lonceng) agar tidak ada dua lonceng dan ruang atas tidak terbuang.

---

## 5. Komponen kunci

### Header Beranda
- Avatar inisial + nama pengguna (kecil) dan periode berjalan, mis. "Desember 2026", sebagai judul.
- Lonceng (tombol bulat) dengan **titik merah** bila ada draf di Inbox.

### Kepala Beranda yang digeser
Tiga halaman dengan tinggi sama: total saldo, **Sisa aman** (tombol "Boleh beli nggak?"), dan **target terdekat**. Penanda halaman bisa diketuk. Tupi berdiri tetap di bawahnya; kalimat, ekspresi, dan benda yang dipegang mengikuti halaman.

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

### Tupi (maskot)
- Tupai bersyal dongker, digambar dengan Canvas dari kerangka berpegas (`TupiRig` = gerak, `TupiDraw` = gambar). Sketsa asalnya `branding/concepts/tupi.html`. Tubuhnya satu bentuk; ekornya satu kurva, tidak pernah dipotong.
- Momen (`TupiAct`): menyapa, menangkap koin, menutup mata dengan ekor saat saldo disembunyikan, mendengarkan, membaca struk, memeluk ekor saat khawatir, merayakan, dan tidur (pukul 23.00–05.00 atau Inbox kosong).
- Ekspresi di Beranda mengikuti kondisi: senang (< 75% batas), khawatir (75–99%), sedih (≥ 100%).
- **Form catat:** Tupi tetap ada dan **memegang karakter kategori yang dipilih**. Saat kategori diganti, bendanya ikut berganti.
- **Koko** tetap ada sebagai koin: yang ditangkap Tupi, gagang tombol geser, dan hujan koin.
- Menyentuh layar tidak mengubah apa pun selain arah mata; gulir dan ketuk tetap biasa.

### Papan angka
Tombol 4×4: angka, `000`, `+`, `−`, `=`, `C`, hapus. Hitungan tampil di atas nominal (`25.000 + 8.000`). Terbuka saat mencatat baru, tertutup saat mengubah; ketuk nominal untuk membuka. Tidak pernah tampil bersamaan dengan papan ketik HP.

### Geser untuk konfirmasi
`SlideToConfirm`, hanya untuk melunasi utang dan memakai dana cadangan. Dilepas sebelum 80% = kembali. Pembaca layar cukup mengetuk dua kali. **Menyimpan transaksi biasa tetap satu ketukan.**

### Perayaan
Transaksi biasa: kartu kecil yang tidak menghalangi sentuhan. Layar penuh hanya untuk target tercapai dan utang lunas. Jangan ditambah untuk hal yang terjadi setiap hari.

### Perkenalan
Lima langkah untuk pemasangan baru: kenalan, suasana, dompet, tanggal gajian, siap. Bisa dilewati kapan saja dan isian yang sudah ada tetap disimpan. Pengguna lama tidak pernah melihatnya.

### Keluarga karakter
- Benda sehari-hari dengan wajah yang sama: mata oval, senyum, pipi koral. Digambar lewat kode di kanvas 64×64 (`ui/components/Characters.kt`), kuncinya sama dengan `AppIcons`. Ikon baru **wajib** punya karakter (dijaga `CharactersTest`).
- Ekspresi target tabungan: tidur (< 5%), tenang (< 40%), senang (< 80%), tertawa (≥ 80%).

### Kartu kebiasaan mencatat
Tujuh koin untuk tujuh hari terakhir di Beranda. Hari ini yang masih kosong belum memutus hitungan; teksnya mengajak, tidak menegur.

### Pintasan
Empat karakter bulat di Beranda: Suara, Scan struk, Transfer, Semua menu.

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
2. **Pegas:** semua elemen memakai pegas tanpa pantulan (redaman 1). Pengecualian: Tupi, karakter yang baru dipilih, dan ikon tab aktif di Ceria.
3. **Skeleton:** Beranda, Dompet, Insight, Rencana, dan Riwayat menampilkan kerangka berkilau yang meniru bentuk kontennya selama data pertama dimuat, lalu memudar ke konten (320 ms).
4. **Haptic** saat menyimpan, menggeser item, berpindah tab, menekan/menahan `+`, mengetuk Tupi, dan tiap tombol papan angka.
5. **Count-up** angka saldo & pengeluaran saat layar pertama dimuat dan saat berubah.
6. **Daftar hidup:** item transaksi yang ditambah/dihapus bergeser dan memudar (`animateItem`); kartu kalkulator membuka/menutup dengan animasi tinggi.
7. **Snackbar** hapus 4 detik dengan Urungkan, muncul di atas bilah navigasi; tidak ada dialog konfirmasi kecuali hapus dompet/profil dan keluar akun.

---

## 7. Ikon aplikasi
Logo **v6 "Tupi"**: kepala Tupi di atas gradasi langit `#C4E9FD → #8CCDF3`. Hanya kepala, karena badan utuh kehilangan detail di ukuran kecil. Layar pembuka Android 12+ memakai latar `#A6DCFA`. Ikonnya tidak berubah saat suasana diganti.

| Berkas | Isi |
|---|---|
| `branding/duitku-icon.svg` | Master vektor (108×108, area aman lingkaran r=33) |
| `res/drawable/ic_launcher_background.xml` | Latar langit ikon adaptif |
| `res/drawable/ic_launcher_foreground.xml` | Kepala Tupi (bentuk sama dengan `TupiDraw.kt`) |
| `res/drawable/ic_launcher_monochrome.xml` | Versi satu warna Android 13+ (mata, hidung, dan senyum dilubangi) |
| `branding/concepts/` | Sketsa Tupi (`tupi.html`), alur interaktif (`alur-interaktif.html`), calon karakter, konsep Ceria/Tenang |
| `branding/archive/` | Logo lama (v1 dompet, v2 uang & koin, v3 dompet karamel, v4 Koko hitam, v5 Koko & limau) |
