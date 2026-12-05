# TAPRO - Tape Production System

Aplikasi desktop (Java Swing + MySQL/MariaDB) untuk mencatat pembelian bahan baku, produksi, persediaan, dan penjualan
usaha Harum Sari "Tape Ketan Asli Cibeureum", Kuningan.
Proyek mata kuliah Pemrograman Desktop (TINFCW242108), Universitas Kuningan. **Pengumpulan Tahap 2: Implementasi Aplikasi.**


| | |
|---|---|
| Pembuat | Azyumardi Azra Mirfah (NIM 20250810046) |
| Mata kuliah | Pemrograman Desktop (TINFCW242108) |
| Dosen pengampu | Rio Andriyat Krisdiawan, S.Kom., M.Kom. |
| Program studi | S1 Teknik Informatika, Universitas Kuningan |
| Periode | 2026 Ganjil (Tahap 3: Pelaporan dan Produk Akhir) |

## Status modul (Tahap 2)
| Modul | Status |
|---|---|
| Login, kata sandi BCrypt, jejak login (berhasil/gagal/logout) | Selesai |
| Tiga peran: **Owner**, **Admin IT**, **Petugas/Kasir** (menu, dashboard, dan otorisasi di DAO) | Selesai |
| Data master (CRUD + cari + filter): Pengguna, Pemasok, Bahan Baku, Produk | Selesai |
| Penjualan master-detail, commit/rollback, uang diterima + kembalian, harga dikunci dari master | Selesai |
| Pembelian Bahan, Produksi (bahan + biaya lain + biaya/unit), Produk Rusak (semuanya dengan transaksi) | Selesai |
| Stok bahan dan produk jadi | Selesai |
| Sistem Admin IT: konfigurasi, log audit, cadangan database (mysqldump) | Selesai |
| Laporan JasperReports (PDF, gaya formal) dan struk 80 mm | Tambahan (luaran Tahap 3, sudah tersedia) |
| Konfirmasi "Yakin ingin keluar?" saat Logout (semua peran) | Selesai |

## Peran dan hak akses
| | Owner | Admin IT | Petugas/Kasir |
|---|---|---|---|
| Dashboard | kinerja usaha 30 hari | akun dan keamanan | operasional miliknya |
| Penjualan | lihat semua (baca saja) | - | catat, ubah status (miliknya) |
| Pembelian, Produksi, Produk Rusak | lihat | - | catat dan koreksi |
| Stok | lihat | - | lihat |
| Laporan | ya | data master | stok bahan, penjualan miliknya |
| Pengguna, konfigurasi, log audit, cadangan | - | ya | - |
| Master Produk/Bahan/Pemasok | - | kelola | - |

**Pencatatan hanya oleh Petugas/Kasir** (penjualan, pembelian bahan, produksi, produk rusak); Owner hanya melihat, Admin IT
tidak menyentuh transaksi bisnis, sehingga kolom "Dicatat oleh" selalu berisi petugas.

Aturan ini didefinisikan di satu tempat (`auth/Izin.java`) dan diperiksa **di DAO** (`Otorisasi.wajib`), bukan hanya
dengan menyembunyikan menu. Petugas hanya dapat melihat/mengubah transaksi miliknya; Admin IT tidak dapat menyentuh
transaksi bisnis; akun terakhir Admin IT tidak dapat dinonaktifkan/dihapus.

## Sumber data
| Data | Sumber |
|---|---|
| Data master produk (nama produk, kategori, harga jual) | **Dari mitra** (wawancara dengan pemilik usaha, 21 Oktober 2026) |
| Data transaksi (penjualan, pembelian bahan, produksi, produk rusak) | **Simulasi**, disusun mengikuti pola usaha mitra |
| Data pemasok, nama pembeli, dan akun pengguna | **Simulasi** (contoh untuk pengujian dan presentasi) |

Data transaksi dan pemasok tidak diperoleh dari mitra karena mitra tidak bersedia membagikannya dengan alasan kerahasiaan
dan privasi usaha. Karena itu keduanya disimulasikan dan **bukan catatan resmi mitra**.

## Akun awal
`owner` / `owner123` (Owner), `admin` / `admin123` (Admin IT), `petugas` / `petugas123` (Petugas/Kasir),
`petugas2` (nonaktif, untuk uji penolakan login). Akun ini hanya untuk pengujian dan presentasi; ganti kata sandi
sebelum dipakai sungguhan.

## Basis data
Impor **satu berkas**: `sql/tapro_tahap2.sql` (membuat ulang database `db_tapro`: 11 tabel inti + 2 tabel pendukung
`log_aktivitas` dan `konfigurasi`, 4 view, akun 3 peran, data master, dan data uji). ERD: `docs/ERD_TAPRO.png`.

**Data demo (opsional, untuk presentasi):** setelah itu impor `sql/tapro_demo.sql`. Berkas ini mengganti data uji dengan
transaksi simulasi 90 hari terakhir (tanggal relatif terhadap hari impor): sekitar 440 penjualan, 47 pembelian bahan,
81 produksi, dua petugas aktif (Rina dan Ade) yang mencatat bergantian, dan stok yang konsisten. Aman diimpor ulang.
Seluruh transaksi di berkas ini adalah data simulasi, bukan catatan resmi mitra; data master produk tetap mengacu pada
data dari mitra.

**Jalankan uji otomatis pada database hasil `tapro_tahap2.sql` saja** (sebelum impor data demo). Setelah data demo
diimpor, impor ulang `tapro_tahap2.sql` bila ingin menjalankan tes lagi.

## Laporan JasperReports (8 laporan, menu **Laporan**)
| No | Laporan | Jenis | Owner | Admin IT | Petugas/Kasir |
|---|---|---|---|---|---|
| 1 | Data Master Produk | Data master | ya | ya | - |
| 2 | Penjualan Periode | Transaksi ber-parameter (rentang tanggal) | semua transaksi | - | hanya miliknya |
| 3 | Rekap Penjualan per Produk | Rekapitulasi bergrafik | ya | - | - |
| 4 | Stok Bahan Baku | Data master | ya | ya | ya |
| 5 | Pembelian Bahan Periode | Transaksi ber-parameter | ya | - | - |
| 6 | Produksi dan Biaya Periode | Transaksi ber-parameter | ya | - | - |
| 7 | Kinerja Usaha | Rekapitulasi bergrafik | ya | - | - |
| 8 | Penjualan Harian | Ber-parameter (satu tanggal): harga, stok awal, terjual, stok akhir, pendapatan per produk | ya | - | - |

Struk 80 mm (Penjualan > Riwayat > Cetak Struk, atau setelah transaksi tersimpan) bukan bagian dari delapan laporan.
Templat: `src/main/resources/laporan/*.jrxml`; data dari `LaporanDao` / `PenjualanDao.dataStruk`; dikelola `report/LaporanJasper`.
Kop laporan dan struk mengikuti Sistem > Konfigurasi (Admin IT).

## Struktur
```
tapro/
|-- pom.xml                         Maven: dependensi + pembuat JAR
|-- config.properties               Pengaturan koneksi (tidak di-commit)
|-- config.properties.example       Contoh pengaturan (di-commit)
|-- sql/tapro_tahap2.sql            Basis data lengkap (satu berkas impor)
|-- sql/tapro_demo.sql              Transaksi simulasi 90 hari (opsional, untuk presentasi)
|-- docs/ERD_TAPRO.png              ERD
`-- src/
    |-- main/java/com/tapro/
    |   |-- App.java                Titik masuk
    |   |-- model/                  Kelas data (Pengguna, Pemasok, BahanBaku, Produk, Penjualan, ...)
    |   |-- dao/                    Akses data: SEMUA SQL di sini, PreparedStatement
    |   |-- view/                   Halaman Swing, tanpa SQL
    |   |-- util/                   DBConnection, PasswordUtil (BCrypt), Session, Validator, Format
    |   |-- auth/                   Izin dan Otorisasi (hak akses per peran)
    |   |-- ui/                     Tema, ikon, komponen tampilan bersama
    |   `-- report/                 LaporanJasper (pengisi dan pengekspor laporan)
    |-- main/resources/             img/, fonts/, laporan/*.jrxml
    `-- test/java/com/tapro/        UjiFungsiMandiri (102 skenario), UjiLaporanJasper (18 skenario), UjiTampilan
```

## Teknologi
Java 17+, Swing (FlatLaf), MySQL 8 / MariaDB 10.x (JDBC), BCrypt (jBCrypt), JasperReports 6.20.6, Maven.

## Menjalankan
**NetBeans (12 atau lebih baru):** *File > Open Project*, pilih folder ini (proyek Maven), tunggu dependensi diunduh,
lalu jalankan `App.java`. **VS Code:** pasang JDK 17+ dan *Extension Pack for Java*, buka folder ini, jalankan `App.java`.

1. Jalankan MySQL/XAMPP. Di phpMyAdmin klik ikon **Home** (level server), tab **Import**, impor `sql/tapro_tahap2.sql`.
   (Skrip menghapus dan membuat ulang database `db_tapro` beserta data ujinya.)
2. Salin `config.properties.example` menjadi `config.properties`, lalu sesuaikan alamat, user, dan sandi MySQL.
3. Jalankan `App.java`, lalu masuk dengan salah satu akun awal di atas.

## Paket distribusi (siap pakai tanpa IDE)
Paket `Tapro_Distribusi` berisi `tapro-1.0.0.jar`, `jalankan_tapro.bat`, `BACA_SAYA.txt`, `config.properties.example`,
`tapro_tahap2.sql`, `tapro_demo.sql`, dan contoh hasil ekspor laporan (PDF). Cara pemasangan lengkap ada di `BACA_SAYA.txt`.
Singkatnya: pasang Java 17+ dan XAMPP, impor `tapro_tahap2.sql`, lalu klik dua kali `jalankan_tapro.bat`.
Pengaturan koneksi ada di `config.properties` di luar JAR sehingga dapat diubah tanpa kompilasi ulang. Paket ini sudah
diuji pada komputer lain selain komputer pengembangan.

## Uji fungsi mandiri
Setelah mengimpor `sql/tapro_tahap2.sql`, jalankan `UjiFungsiMandiri` (102 skenario) dan `UjiLaporanJasper` (18 skenario).
Setiap skenario dicetak LULUS atau GAGAL, dan baris terakhir berisi ringkasan jumlah LULUS dan GAGAL.
Pengujian membersihkan data yang dibuatnya sendiri.

## Membuat JAR
```
mvn clean package
```
Hasil: `target/tapro-1.0.0.jar`. Letakkan `config.properties` di folder yang sama dengan JAR lalu jalankan `java -jar tapro-1.0.0.jar`.
