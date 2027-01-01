# PRD Duitku

Diperbarui: 1 Januari 2027 · Versi dokumen: 1.0

## Ringkasan

Duitku adalah aplikasi Android pencatat keuangan pribadi dan usaha kecil yang bekerja offline lebih dulu, dengan AI, ketik cepat, dan auto-import notifikasi bank sebagai jalan pintas mencatat. Semua fitur terbuka tanpa langganan, dan satu-satunya layanan cloud (Worker AI) memakai paket gratis karena aplikasi ini untuk pemakaian pribadi.

**Visi:** mencatat uang semudah mengirim chat, dan memahami ke mana uang pergi dalam satu kali lihat.

**Tujuan versi 1.0:**

1. Mencatat transaksi dalam 3 ketukan atau 1 pesan chat.
2. Saldo setiap dompet selalu benar, termasuk transfer dan penyesuaian.
3. Data aman: tetap ada saat offline, tercadang ke cloud milik sendiri, dan bisa dipulihkan di HP baru.
4. Insight yang bisa ditindaklanjuti: anggaran, tren, dan catatan otomatis.
5. Biaya operasional Rp 0 per bulan (Cloudflare Workers free, Gemini free tier).

## Latar belakang

Duitku dibuat ulang dari nol dengan aplikasi Catat-in sebagai referensi fitur, karena fitur terbaik Catat-in dikunci di paket Pro dan datanya tersimpan di server pihak lain. Analisa APK Catat-in (Kotlin, Compose, Room, Supabase, Gemini/AI, ML Kit) menghasilkan 25 fitur yang menjadi dasar dokumen ini.

Masalah yang diselesaikan:

- **Fitur terkunci:** di Catat-in, dompet dibatasi 3, riwayat dan laporan lama dibatasi, ekspor PDF/Excel serta scan struk dan AI berkuota. Di Duitku semuanya terbuka.
- **Kepemilikan data:** data Duitku hanya ada di HP pengguna dan di folder backup pilihannya sendiri, bukan di server pihak lain.
- **Mencatat itu membosankan:** pengguna berhenti mencatat bila butuh banyak ketukan. Duitku menyediakan form 3 ketukan, asisten chat, scan struk, ketik cepat, suara, dan auto-import notifikasi bank.

Kode, nama, logo, dan teks Duitku ditulis sendiri; tidak ada kode atau aset Catat-in yang disalin, dan backend Catat-in tidak dipakai.

## Pengguna

Pengguna utama adalah pemilik aplikasi sendiri; satu akun bisa memegang beberapa profil keuangan (pribadi dan usaha) yang terpisah datanya.

| Persona | Kebutuhan utama | Fitur kunci |
| --- | --- | --- |
| Pribadi: karyawan dengan beberapa rekening dan e-wallet | Tahu saldo tiap dompet, sisa uang sampai gajian, ke mana uang habis | Dompet & transfer, anggaran, Insight, auto-import notifikasi |
| Usaha kecil (UMKM): pemilik warung atau jasa | Pisahkan uang usaha dari pribadi, pantau arus kas harian | Profil Usaha dengan kategori bawaan usaha, laporan per periode, ekspor |
| Pencatat sibuk | Mencatat tanpa membuka form panjang | Tombol + (tahan = langsung catat), asisten chat, ketik cepat, suara, scan struk, Bagikan ke Duitku |

Bahasa antarmuka: Indonesia, mata uang Rupiah, zona waktu Asia/Jakarta.

## Ruang lingkup

Versi 1.0 mencakup semua fitur yang dipetakan dari Catat-in, minus monetisasi, ditambah perbaikan kecil (sisa aman per hari, catatan otomatis).

**Termasuk:**

- Aplikasi Android (minSdk 26, targetSdk 36), offline-first.
- Pencatatan, dompet, kategori, multi-profil, riwayat, Insight, laporan & ekspor.
- Anggaran, target tabungan, tagihan rutin, kalkulator realita.
- Auto-import notifikasi bank/e-wallet, scan struk, input suara, ketik cepat, Bagikan ke Duitku, asisten AI, Inbox draf.
- Backup otomatis harian ke folder pilihan, PIN & biometrik, widget (saldo & catat cepat; pengeluaran hari/minggu/bulan), notifikasi (pengingat malam, ringkasan & tagihan, peringatan anggaran), tema terang/gelap.

**Tidak termasuk:**

- Langganan Pro, iklan, pembelian dalam aplikasi, promo dari server.
- Versi iOS dan dashboard web (web hanya opsi lanjutan, belum dijadwalkan).
- Rilis publik di Play Store; aplikasi dipasang manual (APK) untuk pemakaian pribadi.
- Berbagi satu profil dengan orang lain secara real-time.
- Koneksi langsung ke API bank (data bank hanya dibaca dari notifikasi di HP).

## Arsitektur & teknologi

Duitku adalah aplikasi offline-first tanpa database cloud: Room di HP menyimpan semua data, backup otomatis harian menyalinnya ke folder pilihan pengguna, dan satu Cloudflare Worker menjadi perantara ke Gemini untuk asisten dan scan struk.

```mermaid
flowchart LR
    subgraph HP["HP pengguna"]
        APP["Aplikasi Duitku<br/>Compose: 5 tab + tombol +<br/>Room: semua data, offline<br/>AutoBackup: JSON harian<br/>AiService: asisten & scan"]
    end
    subgraph CF["Cloudflare Workers (free)"]
        WK["duitku-ai<br/>/ai-assistant<br/>/scan-receipt<br/>KV: batas harian"]
    end
    subgraph EXT["Layanan luar"]
        GEM["Gemini API<br/>free tier, output JSON"]
        DIR["Folder backup<br/>di HP / Google Drive"]
    end
    APP -- "AI, scan (token aplikasi)" --> WK
    WK -- prompt --> GEM
    APP -- "backup harian" --> DIR
```

Tidak ada server yang bisa "dijeda": aplikasi jalan penuh tanpa internet, dan Cloudflare Worker tidak di-pause saat jarang dipakai. Kunci Gemini hanya ada sebagai secret di Worker, tidak pernah di HP.

| Lapisan | Teknologi |
| --- | --- |
| Aplikasi | Kotlin 2.1, Jetpack Compose + Material 3, Navigation Compose, DI manual (AppContainer) |
| Data lokal | Room 2.7 (auto-migration), soft delete |
| Backup | JSON harian ke folder pilihan (Storage Access Framework), simpan 14 file terakhir; ekspor/impor manual |
| AI | Cloudflare Worker (TypeScript, deploy otomatis dari GitHub) → Gemini API free tier, output JSON terstruktur; model lewat var `GEMINI_MODEL` |
| Klien AI | Ktor 3.2.4 + OkHttp, kotlinx.serialization |
| Pengingat | AlarmManager (tahan Doze), dipasang ulang saat HP menyala ulang; WorkManager untuk cek anggaran & backup |
| Build | AGP 8.11, Gradle 8.13, minSdk 26, targetSdk 36, R8 untuk release |

## Fitur: pencatatan inti

Pencatatan inti sudah dibuat dan berjalan sepenuhnya offline; saldo dompet selalu dihitung dari transaksi, tidak disimpan terpisah. Status di tabel fitur: **Dibuat** = kode ada dan terkompilasi (uji di HP menyusul), **Rencana** = belum dibuat, dengan fasenya.

| ID | Fitur | Kebutuhan | Status |
| --- | --- | --- | --- |
| P-01 | Catat transaksi | Pengeluaran/pemasukan dengan nominal, kategori, dompet, tanggal, catatan. Simpan ≤ 3 ketukan: nominal → kategori → Simpan. Dompet terakhir dan tanggal hari ini jadi bawaan | Dibuat |
| P-02 | Kategori favorit di depan | Grid kategori diurutkan dari yang paling sering dipakai | Dibuat |
| P-03 | Ubah & hapus | Semua transaksi bisa diubah; hapus memunculkan snackbar Urungkan, bukan dialog | Dibuat |
| P-04 | Transfer antar dompet | Dua transaksi berpasangan (keluar & masuk) dengan link id sama; tidak dihitung sebagai pemasukan/pengeluaran; hapus satu sisi = hapus keduanya | Dibuat |
| P-05 | Dompet | Tak terbatas; ikon, warna, saldo awal; Dompet Utama tidak bisa dihapus; hapus dompet menghapus transaksinya | Dibuat |
| P-06 | Penyesuaian saldo | Masukkan saldo sebenarnya + alasan, lihat selisih, lalu konfirmasi kedua sebelum disimpan (bisa diurungkan). Selisih dicatat sebagai **koreksi saldo** tersendiri: tetap ada di riwayat (filter "Koreksi saldo") agar saldo bisa ditelusuri, tetapi tidak pernah dihitung sebagai pemasukan/pengeluaran; peringatan bila selisih besar | Dibuat |
| P-07 | Detail dompet | Saldo beranimasi, aksi Transfer/Sesuaikan/Ubah, masuk/keluar per bulan, transaksi per hari | Dibuat |
| P-08 | Kategori | Bawaan per jenis profil (17 pribadi, 14 usaha) + kustom dengan ikon & warna; hapus tidak merusak riwayat | Dibuat |
| P-09 | Multi-profil | Profil Pribadi/Usaha terpisah, masing-masing punya dompet & kategori bawaan; ganti profil dari Lainnya | Dibuat |
| P-10 | Riwayat | Per bulan, filter jenis/dompet/kategori, cari catatan/kategori/nominal, dikelompokkan per hari dengan total harian | Dibuat |
| P-11 | Gestur | Geser kiri = hapus (Urungkan), geser kanan = ubah | Dibuat |
| P-12 | Lampiran foto struk | Simpan foto struk bersama transaksi | Dibuat |

## Fitur: analisa

Beranda, Insight, proyeksi, dan ekspor CSV/PDF sudah dibuat. Semua angka analisa mengabaikan transfer dan penyesuaian saldo.

| ID | Fitur | Kebutuhan | Status |
| --- | --- | --- | --- |
| A-01 | Beranda | Header: pengeluaran bulan ini (beranimasi), saldo total & jumlah dompet, 3 statistik (rata-rata/hari, jumlah transaksi, pengeluaran terbesar). Ganti bulan dengan panah atau geser | Dibuat |
| A-02 | Kartu dompet | Baris kartu dompet yang bisa digeser; ketuk = detail dompet | Dibuat |
| A-03 | Grafik tren | Pengeluaran harian; ketuk titik untuk melihat nominal hari itu | Dibuat |
| A-04 | Kategori teratas | 4 kategori terbesar dengan porsi dari total; ketuk = riwayat kategori itu | Dibuat |
| A-05 | Insight per periode | Bulan, kuartal, tahun; bebas digeser ke periode lama; persentase naik/turun dibanding periode sebelumnya | Dibuat |
| A-06 | Rincian kategori | Bar per kategori, ketuk untuk melihat transaksinya | Dibuat |
| A-07 | Catatan otomatis | Aturan sederhana: rasio tabungan (target 20%), kategori ≥ 30% pengeluaran, ≥ 5 transaksi < Rp 20rb, ≥ 3 pengeluaran di atas jam 21.00 | Dibuat |
| A-08 | Proyeksi | Perkiraan pengeluaran sampai akhir bulan dan setahun dari laju saat ini | Dibuat |
| A-09 | Sisa aman per hari | Sisa anggaran dibagi sisa hari sampai akhir periode | Dibuat |
| A-10 | Ekspor laporan | PDF (cetak/bagikan) dan Excel/CSV per periode | Dibuat |

## Fitur: perencanaan

Anggaran per kategori, target tabungan, deteksi tagihan rutin, dan kalkulator realita sudah dibuat.

| ID | Fitur | Kebutuhan | Status |
| --- | --- | --- | --- |
| R-01 | Anggaran | Batas per satu atau beberapa kategori; periode bulanan/mingguan/kustom; progres, sisa, dan label "Hampir habis" di ≥ 90% | Dibuat |
| R-02 | Peringatan anggaran | Notifikasi dan getar halus saat anggaran ≥ 90% dan saat terlampaui | Dibuat |
| R-03 | Target tabungan | Nama, nominal target, tanggal target, ikon, warna; log setor/tarik; status aktif/tercapai/arsip | Dibuat |
| R-04 | Tagihan rutin | Deteksi pengeluaran berulang di tanggal serupa tiap bulan; pengingat sebelum jatuh tempo | Dibuat |
| R-06 | Notifikasi hidup | Pengingat malam (bawaan 19.30) hanya bila hari itu belum ada pemasukan/pengeluaran atau ada draf di Inbox; kabar pagi 08.00: tagihan rutin yang jatuh tempo besok, rekap mingguan (Senin), rekap bulanan (tgl 1), kabar tengah bulan (tgl 15); perayaan streak mencatat (3, 7, 14, 30 hari, …). Semua dihitung di HP, aktif bawaan, bisa dimatikan | Dibuat |
| R-07 | Periode gajian | Tanggal gajian 1–28 (bawaan 1 = kalender), opsional maju ke Jumat bila jatuh akhir pekan. Opsional periode mulai sehari setelah gajian (gajian 5 → periode 6–5); gaji yang dicatat s.d. 3 hari sebelum periode dihitung untuk periode baru. Batas bulanan, anggaran bulanan, Insight "Bulan", widget, peringatan, rekap, dan proyeksi memakai periode ini | Dibuat |
| R-08 | Alokasi gaji | Rencana jadi satu halaman: kartu gaji periode (gaji bersih dicatat sendiri; tombol "Catat gaji" mengisi kategori Gaji & dompet gaji) lalu tiga kelompok Kebutuhan / Keinginan / Dana darurat & tabungan berisi jatah, terpakai, sisa, aman per hari, dan rincian per kategori. Kebutuhan memuat tagihan mendatang & batas per kategori, Keinginan memuat batas per kategori, Tabungan memuat dana darurat (3–6× jatah kebutuhan) & target tabungan. Kelompok tiap kategori diatur di layar Kategori dan tampil di form transaksi ("Masuk ke: …"). Dasar pembagian = gaji + pemasukan sampingan yang sudah masuk (usaha, jasa, bonus, THR, bunga) dengan persentase sama; kartu menampilkan sumbernya terpisah dan tiap kelompok menulis "jatah: gaji X + sampingan Y". Jual beli dicatat keuntungannya saja. Batas di Beranda = jatah kebutuhan + keinginan setelah ada gaji/pemasukan. Tanpa alokasi: batas bulanan, batas per kategori, target tabungan, tagihan | Dibuat |
| R-09 | Pengingat gaji | Tanggal gajian dan sehari sesudahnya pukul jam pengingat malam (bawaan 19.30), bila gaji periode itu belum dicatat; ketuk membuka form gaji. Auto-import mengarahkan pemasukan bank rekening gaji (CIMB → OctoSav, dsb.) ke dompet gaji dan menandainya Gaji bila ada kata kunci payroll atau masuk 0–3 hari sejak tanggal gajian | Dibuat |
| R-10 | Potongan admin otomatis | Per dompet (opsional): nominal per bulan dan tanggal potongan (hari terakhir bila bulan lebih pendek). Dicatat sebagai pengeluaran kategori "Biaya admin" (kelompok Kebutuhan) dengan tanggal potongan, saat aplikasi dibuka atau oleh worker pagi/malam; potongan yang terlewat bulan lalu dikejar, tidak pernah ganda, dan tidak mundur sebelum diatur | Dibuat |
| R-11 | Bunga dompet | Per dompet (opsional): bunga % p.a., harian atau bulanan (tanggal kredit), pajak 20% opsional. Harian: dihitung dari saldo akhir hari, dicatat otomatis ke satu pemasukan "Bunga" per dompet per bulan (koreksi nominal dipertahankan, hari terlewat dikejar maks. 62 hari, tidak ganda). Bulanan: perkiraan masuk Inbox pada tanggal kredit untuk dikonfirmasi. Dompet menampilkan uang pokok vs bunga terkumpul dan bunga bulan ini. Bunga bukan gaji (tidak jadi dasar alokasi) dan ikut ringkasan AI | Dibuat |
| R-12 | Utang & cicilan | Kartu di Rencana: utang (cicilan, kartu kredit, paylater, pinjaman pribadi) dengan total, sudah dibayar sebelum dicatat, cicilan per bulan, tanggal jatuh tempo, bunga % p.a. Pembayaran = pengeluaran biasa (kategori Tagihan) yang ditautkan ke utang; cicilan lama bisa ditautkan dari riwayat. Sisa utang, perkiraan lunas, penanda "belum dibayar periode ini", rasio cicilan terhadap pemasukan (aman ≤ 30%, maks 35%) masuk skor kesehatan dan ringkasan AI (tanpa nama utang). Refund/cashback mengurangi angka terpakai, bukan pemasukan; kartu Tabungan menampilkan sisa uang periode vs yang sudah disisihkan dan dampak belanja berlebih | Dibuat |
| R-13 | Kekayaan bersih | Kartu di tab Dompet: aset (dompet harian + tabungan + investasi) − sisa utang, perubahan vs akhir bulan lalu (riwayat bulanan 24 bulan, dicatat saat aplikasi dibuka dan kerja harian). Tanda "Dompet investasi" per dompet: dihitung aset tapi tidak sebagai dana darurat. Rasio utang thd aset (sehat ≤ 50%) masuk skor kesehatan; ringkasan AI memuat aset, aset likuid, utang, dan riwayat 6 bulan | Dibuat |
| R-14 | Dana cadangan tahunan | Target tabungan bertanda "Dana cadangan tahunan" (berulang): biaya tahunan (pajak kendaraan, premi asuransi, Lebaran) dengan jatuh tempo; tampil "sisihkan X/bulan" di kartu Kebutuhan. Setoran dihitung ke Kebutuhan (bukan Tabungan); "Pakai dana" mencatat penarikan yang mengimbangi pengeluarannya, menggeser jatuh tempo +1 tahun, lalu membuka form pengeluaran. Target dana darurat 6–12× jatah kebutuhan bila pemasukan tidak tetap ≥ 25% (selain itu 3–6×), juga di skor kesehatan | Dibuat |
| R-15 | Animasi & kurangi animasi | Shared element (transaksi ↔ form, draf ↔ form, avatar ↔ Pengaturan, Kalkulator realita), pegas, morph ikon/chip/tombol +, stagger, animasi tata letak, angka berputar, animasi keluar. "Kurangi animasi" di Pengaturan › Tampilan (otomatis aktif bila animasi sistem Android dimatikan): gerak diganti pudar singkat. | Dibuat |
| R-16 | Sisa Aman & "Boleh beli?" | Halaman kedua di kepala Beranda: saldo dompet harian − titipan − tagihan rutin dan cicilan sampai akhir periode − sisa jatah kategori − tabungan target yang masih di dompet harian − jatah tabungan yang belum disisihkan, plus angka per hari. Tagihan di kategori beranggaran tidak dikurangkan dua kali; tagihan yang lewat ≤ 7 hari dan belum tercatat tetap dihitung. Ketuk: rincian dan cek harga barang dengan jawaban Boleh / Pikir lagi / Tunggu dulu / Uangnya belum cukup, bisa memakai jatah satu kategori. Hanya menghitung, tidak mencatat | Dibuat |
| R-17 | Piutang & titipan | Kartu di Rencana: uang yang dipinjam orang dan uang orang lain yang dipegang, dengan nama, keterangan, tempo, bayar sebagian, dan tambah nominal. Uangnya mengubah saldo dompet tetapi tidak dihitung pemasukan/pengeluaran; bisa dicatat tanpa mengubah saldo bila sudah terjadi. Piutang masuk kekayaan bersih, titipan dikeluarkan dari aset dan Sisa Aman. Ikut backup JSON; sisa tidak hilang bila dompetnya dihapus | Dibuat |
| R-18 | Suasana aplikasi | Pengaturan › Tampilan: **Ceria** (bawaan; langit pagi dengan kartu pastel, ikon benda berwarna, maskot Tupi yang bergerak dan memegang kategori terpilih, perayaan singkat) atau **Tenang** (netral, ikon garis, tanpa perayaan). Tata letak dan alur sama; widget ikut berganti warna; terpisah dari "Kurangi animasi" | Dibuat |
| R-19 | Kebiasaan mencatat | Kartu di Beranda: jumlah hari berturut-turut dan tujuh koin untuk tujuh hari terakhir. Hari ini yang belum terisi belum memutus hitungan; penyesuaian saldo dan transfer tidak dihitung | Dibuat |
| R-20 | Papan angka | Papan angka besar di form catat dengan `000` dan hitungan tambah/kurang; kategori tampil dua baris yang digeser | Dibuat |
| R-21 | Semua menu | 27 fitur dalam satu halaman yang bisa dicari, langsung menuju bagiannya | Dibuat |
| R-22 | Geser konfirmasi & perayaan | Melunasi utang dan memakai dana cadangan dikonfirmasi dengan geser. Satu layar penuh saat target tercapai atau utang lunas (Ceria) | Dibuat |
| R-23 | Perkenalan | Lima langkah untuk pemasangan baru: suasana, dompet dan saldo awal, tanggal gajian. Bisa dilewati; pengguna lama tidak melihatnya | Dibuat |
| R-11 | Transfer satu baris | Di Beranda dan Riwayat (semua dompet) transfer tampil satu baris "Asal → Tujuan"; di tab Dompet dan Riwayat per dompet tetap tercatat di masing-masing dompet dengan keterangan "ke …" / "dari …" | Dibuat |
| R-05 | Kalkulator realita | 5 alat: realita gaji (per jam/detik), realita umur, hutang tidur, biaya rokok, jebakan langganan (mulai dari satu baris contoh); kartu hasil yang bisa dibagikan | Dibuat |

## Fitur: otomatisasi & AI

Semua fitur otomatisasi sudah dibuat: asisten AI, scan struk, ketik cepat, Bagikan ke Duitku, Inbox, auto-import notifikasi, dan input suara (offline). Semua hasil otomatis masuk sebagai **draf** yang ditinjau dulu, tidak pernah langsung jadi catatan.

| ID | Fitur | Kebutuhan | Status |
| --- | --- | --- | --- |
| O-01 | Lembar tombol + | Pengeluaran/Pemasukan/Transfer + Scan struk, Tanya asisten, Suara; tahan tombol + = langsung form pengeluaran | Dibuat |
| O-02 | Asisten AI | Chat bahasa sehari-hari → draf transaksi (maks 10 per pesan) atau jawaban analisa: ringkasan, perbandingan, perkiraan "cukup sampai gajian", skor kesehatan (0–100), dan saran. Angka dihitung di HP per periode gajian (periode berjalan + 3 sebelumnya, rencana alokasi, total saldo tanpa nama rekening, target tabungan, tagihan rutin); AI hanya menjelaskan. Persetujuan AI diminta ulang (v2) karena data bertambah; simpan/ubah per draf; menolak topik di luar keuangan | Dibuat |
| O-03 | Scan struk | Kamera atau galeri; foto diperkecil (sisi ≤ 1.600 px, JPEG 85%); Gemini membaca merchant, barang, total, tanggal, kategori; hasil mengisi form catat. Tanpa internet, tanpa persetujuan AI, atau saat AI gagal: struk dibaca di HP (ML Kit, model di dalam aplikasi, foto tidak dikirim) dengan pembaca struk Indonesia sendiri; total perkiraan diberi keterangan | Dibuat |
| O-04 | Ketik cepat | Kolom di lembar tombol +: kalimat bebas ("bakso 25rb gopay") dibaca di HP tanpa internet (nominal, jenis, dompet, tebakan kategori) lalu membuka form terisi. Menggantikan bot Telegram | Dibuat |
| O-05 | Inbox draf | Daftar draf dengan teks asli, hasil bacaan, label Yakin/Perlu cek (keyakinan ≥ 0,6 dan berkategori); Simpan, Ubah, Buang (Urungkan); simpan semua yang yakin; lonceng berbadge di Beranda | Dibuat |
| O-06 | Auto-import notifikasi | NotificationListenerService membaca notifikasi BCA, BRImo, Livin', wondr, BSI, GoPay, DANA, ShopeePay, OVO, LinkAja, Jenius, dll.; parser per sumber dengan unit test; dedupe fingerprint; draf ke Inbox; menyambung ulang otomatis, membaca notifikasi yang terlewat saat terputus, notifikasi bertumpuk dibaca per baris. Arah uang ditentukan dari sisi rekening pengguna ("ke rekening kamu" = masuk, "dari rekening kamu" = keluar); yang tidak jelas tetap jadi draf bertanda Perlu cek. Aplikasi dikenali dari paket atau namanya, dan pengguna bisa menambah atau mematikan aplikasi lewat Pengaturan › Aplikasi yang dibaca | Dibuat |
| O-07 | Catat dengan suara | Layar sendiri dengan mikrofon di dalam aplikasi (izin diminta saat pertama diketuk; bila ditolak memakai jendela suara sistem). Satu kalimat bisa berisi beberapa transaksi; semuanya dicek dulu: kategori, nominal, buang, lalu simpan semua | Dibuat |
| O-08 | Batas pemakaian AI | Maks permintaan AI per hari (bawaan 50, var `AI_DAILY_LIMIT`, dihitung di Workers KV); pesan ramah saat kuota Gemini habis (429) | Dibuat |
| O-09 | Bagikan ke Duitku | Foto struk/bukti transfer dibagikan dari galeri atau aplikasi chat → langsung dibaca di Scan Struk | Dibuat |

## Data & keamanan

Tidak ada akun dan tidak ada database cloud. Data aman lewat backup otomatis, kunci PIN/biometrik, dan backup/restore file.

| ID | Fitur | Kebutuhan | Status |
| --- | --- | --- | --- |
| K-01 | Backup otomatis harian | Pilih folder sekali (di HP, atau Google Drive bila muncul di pemilih folder); file `duitku-backup-YYYY-MM-DD.json` tiap hari, 14 file terakhir disimpan; juga berjalan saat aplikasi dibuka bila sudah lewat sehari; status di Beranda | Dibuat |
| K-02 | Pulihkan di HP baru | Pasang Duitku, lalu Restore dari file backup terbaru | Dibuat |
| K-04 | PIN & biometrik | PIN 6 digit, buka dengan sidik jari/wajah setelah PIN dibuat, kunci saat aplikasi dibuka ulang. PIN disimpan sebagai PBKDF2 120.000 iterasi (format lama diperbarui otomatis saat PIN benar), PIN mudah ditebak ditolak, dan 5 kali salah memicu jeda 30 detik yang makin lama sampai 1 jam | Dibuat |
| K-05 | Backup manual | Ekspor/impor JSON lengkap kapan saja; restore menggabungkan berdasarkan id | Dibuat |
| K-08 | Tanpa cadangan Google | Database dan pengaturan dikecualikan dari cadangan cloud Android; pindah langsung antar-HP dan backup JSON tetap bisa | Dibuat |
| K-07 | Keandalan notifikasi | Pengaturan menampilkan izin notifikasi, alarm tepat waktu, dan bebas optimasi baterai, plus notifikasi uji | Dibuat |

**Aturan keamanan & privasi:**

- Kunci Gemini hanya disimpan sebagai Secret di Cloudflare Worker. APK hanya berisi alamat Worker dan token aplikasi; bila token bocor, yang bisa dipakai hanya kuota AI harian yang dibatasi.
- Sebelum AI pertama kali dipakai, ada layar persetujuan. Yang dikirim ke Gemini: pesan/foto, nama kategori & dompet, total bulan ini & bulan lalu. Saldo dompet dan catatan transaksi tidak dikirim.
- Gemini free tier dapat memakai data untuk meningkatkan layanannya; pengguna diminta tidak mengirim nomor rekening atau PIN.

## UX & desain

Desain v7 memakai satu tata letak dengan dua suasana: **Ceria** (langit pagi dan pastel, ikon benda berwarna, bawaan) dan **Tenang** (netral hitam/putih/abu). Semua layar dibuka dengan kepala langit dan Tupi, dan semua isian tampil sebagai lembar bawah. Bilah bawah dengan gelembung langit untuk tab aktif, transisi layar halus, skeleton saat memuat, dan maskot **Tupi** si tupai. Panduan lengkapnya ada di [DESIGN.md](DESIGN.md).

| Tab | Isi |
| --- | --- |
| Beranda | Sapaan + avatar (buka Pengaturan) + lonceng Inbox, kepala yang digeser (total saldo dengan tombol sembunyikan, Sisa Aman, target terdekat), Tupi dengan gelembung bicara, pintasan Suara/Scan struk/Transfer/Semua menu, progres pengeluaran bulan ini vs batas, kartu kebiasaan mencatat, riwayat per hari |
| Dompet | "Dompet Saya": tombol sembunyikan saldo, slider kartu, aksi bulat Sesuaikan/Ubah/Riwayat/Transfer, arus bulan ini, transaksi per dompet, tambah/hapus dompet |
| + (tengah) | Lembar pilihan cara mencatat; tahan = langsung pengeluaran |
| Insight | Periode bulan/kuartal/tahun, perbandingan, rincian kategori, catatan otomatis, riwayat lengkap, ekspor |
| Rencana | Anggaran, tabungan, tagihan rutin, kalkulator realita |

Profil & Pengaturan (nama, profil keuangan, backup otomatis, keandalan notifikasi, kategori, batas bulanan, suasana aplikasi, tema, sembunyikan saldo utama & dompet) dibuka dari avatar di Beranda.

**Prinsip interaksi:**

- Catat dalam 3 ketukan; dompet dan tanggal mengikuti pilihan terakhir.
- Hapus selalu bisa diurungkan (snackbar 4 detik); dialog konfirmasi hanya untuk hapus dompet, profil, dan keluar akun.
- Status kosong dengan ilustrasi garis dan petunjuk langkah berikutnya; fitur yang belum ada diberi label "Segera".
- Interaktif: count-up angka saldo, geser kepala Beranda, geser kartu dompet, geser baris transaksi, geser untuk melunasi, ketuk titik grafik, getar halus saat menyimpan dan menekan +.

**Identitas visual:**

- Nama **Duitku**, package `com.aamnnr.duitku`; ikon adaptif logo v6 (kepala Tupi di latar langit) beserta versi monokrom.
- Palet Ceria: kepala langit `#A6DCFA`, latar putih, kartu pastel, aksi dongker `#12355B`, limau `#B9E769` khusus tombol +. Palet Tenang: latar `#F2F2F5`, aksi hitam `#1C1C1E`. Pemasukan selalu hijau, pengeluaran merah, transfer biru abu. Nilai lengkap termasuk mode gelap ada di DESIGN.md.
- Tipografi Plus Jakarta Sans (variable font, dibundel), sudut 16–26 dp.
- Tema bisa dipilih: ikuti sistem, terang, gelap.

## Model data

Semua tabel ada di Room (lokal): id UUID teks, nominal Long rupiah, tanggal epoch millis, hapus = soft delete. File backup JSON memakai bentuk baris yang sama.

| Tabel | Kolom penting |
| --- | --- |
| profiles | id, name, type (PERSONAL/BUSINESS), created_at |
| wallets | id, profile_id, name, icon, color, is_default, sort_order, account_suffix, institution, is_deleted |
| categories | id, profile_id, name, type (INCOME/EXPENSE), icon, color, is_default, is_deleted |
| transactions | id, profile_id, type, amount, category_id, wallet_id, note, transaction_date, is_adjustment, linked_transfer_id, transfer_type (OUT/IN), receipt_path, is_deleted |
| budgets, saving_goals, saving_logs | anggaran per kategori, target tabungan, setoran/penarikan |
| notification_drafts | draf auto-import (fingerprint, sumber, nominal, status) |
| settings | key, value (profil aktif, tema, alokasi gaji, kelompok kategori, potongan admin, bunga dompet, folder backup, dll.) |

Saldo dompet = jumlah pemasukan dikurangi pengeluaran di dompet itu, tidak pernah disimpan.

## Kebutuhan non-fungsional

Aplikasi harus terasa instan saat offline dan tidak pernah kehilangan data, dengan biaya operasional Rp 0.

| Aspek | Target |
| --- | --- |
| Offline | Semua fitur pencatatan, analisa, dan perencanaan jalan tanpa internet |
| Kecepatan | Buka aplikasi ke Beranda < 1,5 detik; simpan transaksi < 200 ms; jawaban AI < 10 detik |
| Integritas data | Saldo = hasil hitung transaksi; transfer & penyesuaian ditulis dalam satu transaksi database; migrasi Room tanpa kehilangan data |
| Sinkron | Tidak ada data hilang saat sinkron gagal; dicoba lagi otomatis pada perubahan berikutnya |
| Ukuran APK | Release dengan R8 ≤ 5 MB (saat ini 2,5 MB) |
| Perangkat | Android 8.0 (API 26) ke atas; tampilan HP potret, mode terang & gelap |
| Biaya | Cloudflare Workers free, Gemini free tier; batas AI harian menjaga kuota |
| Bahasa | Antarmuka bahasa Indonesia, format Rupiah id-ID (Rp 1.250.000) |
| Kualitas kode | Kotlin + Compose, arsitektur data/domain/ui; unit test untuk format, validasi draf, parser notifikasi |

## Status & roadmap

Fondasi, desain, MVP offline, dan fitur AI sudah dibuat. Backend Supabase dan bot Telegram sudah dihapus; AI lewat Cloudflare Worker, data hanya di HP dengan backup otomatis.

```mermaid
flowchart LR
    F0["Fase 0 · selesai<br/><b>Setup</b><br/>Kotlin, Compose, Room"] --> F05["Fase 0.5 · selesai<br/><b>Desain</b><br/>Nama, ikon, palet Kopi"]
    F05 --> F1["Fase 1 · selesai<br/><b>MVP offline</b><br/>Transaksi, dompet, kategori, Insight"]
    F1 --> F5["Fase 5 · diuji di HP<br/><b>AI dan online</b><br/>Login, sinkron, asisten, scan, bot, inbox"]
    F5 --> F2["Fase 2 · berikutnya<br/><b>Perencanaan</b><br/>Anggaran, tabungan, ekspor PDF, backup"]
    F2 --> F3["Fase 3<br/><b>Auto-import</b><br/>Notifikasi bank & e-wallet ke Inbox"]
    F3 --> F4["Fase 4<br/><b>Kenyamanan</b><br/>PIN, widget, pengingat, suara, kalkulator"]
    F4 --> R1{{"Gerbang rilis<br/><b>Duitku 1.0</b><br/>Keystore release, semua fitur lolos uji"}}
    classDef now stroke-width:3px
    class F5 now
```

Fase 5 dikerjakan lebih dulu atas permintaan. Urutan berikutnya: perencanaan (anggaran, tabungan, laporan) lalu auto-import notifikasi, sebelum fitur kenyamanan dan rilis 1.0.

**Langkah terdekat:**

- [ ] Uji di HP: login OTP, sinkron, asisten, scan struk, pairing bot, Inbox
- [ ] Siapkan keystore release sendiri dan build release bertanda tangan
- [ ] Mulai Fase 2: anggaran, target tabungan, ekspor PDF/CSV, backup file
- [ ] Kumpulkan contoh teks notifikasi bank/e-wallet untuk parser Fase 3

## Metrik keberhasilan

Karena pemakaian pribadi, keberhasilan diukur dari kebiasaan mencatat dan ketepatan data, bukan jumlah pengguna.

| Metrik | Target | Cara ukur |
| --- | --- | --- |
| Hari mencatat | ≥ 25 dari 30 hari | Hari dengan ≥ 1 transaksi di riwayat |
| Waktu mencatat manual | ≤ 10 detik per transaksi | Uji langsung dengan stopwatch |
| Selisih saldo | Rp 0 dibanding saldo bank/e-wallet di akhir bulan | Jumlah penyesuaian saldo per bulan |
| Draf otomatis diterima | ≥ 80% draf bot/scan/notifikasi disimpan tanpa diubah | Status IMPORTED vs DISCARDED di inbox_drafts |
| Sinkron | 0 kejadian data hilang | Bandingkan jumlah baris lokal vs cloud |
| Biaya bulanan | Rp 0 | Tagihan Cloudflare & Google AI Studio |

## Risiko & pertanyaan terbuka

Risiko terbesar ada pada batasan paket gratis dan format notifikasi bank yang bisa berubah; keduanya punya cadangan yang membuat pencatatan manual tetap jalan.

| Risiko | Dampak | Mitigasi |
| --- | --- | --- |
| HP hilang/rusak | Data hilang | Backup otomatis harian ke folder pilihan (sebaiknya Google Drive); restore di HP baru |
| Kuota Gemini free tier habis atau model berganti | Asisten dan scan gagal sementara | Batas harian, pesan ramah, nama model lewat var `GEMINI_MODEL` di Worker |
| Privasi data di Gemini free tier | Data dipakai Google | Layar persetujuan, kirim data seperlunya, tanpa saldo dan nomor rekening |
| Format notifikasi bank berubah | Auto-import salah baca | Parser per sumber dengan unit test, semua hasil berupa draf yang ditinjau |
| Nama Duitku dipakai payment gateway duitku.com | Bentrok merek bila dipublikasikan | Aman untuk pemakaian pribadi; tinjau ulang nama sebelum rilis publik |
| Rilis masih memakai kunci debug | Update gagal bila APK dibangun di laptop lain | Siapkan keystore release sendiri (`keystore.properties` di luar git) |
| Data hanya di satu HP | Tidak bisa dipakai di dua HP sekaligus | Disengaja (opsi A); bila butuh multi-HP, tambah database (mis. Neon) + Worker |

**Pertanyaan terbuka:**

- [ ] Perlu dipakai di lebih dari satu HP (butuh sinkron)?
- [ ] Daftar bank/e-wallet prioritas untuk auto-import (butuh contoh teks notifikasi asli dari HP)?
- [ ] Dashboard web diperlukan?
