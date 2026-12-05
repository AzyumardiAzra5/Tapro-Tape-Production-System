-- =====================================================================
-- TAPRO (Tape Production System) - Skrip DDL
-- Mata Kuliah : Pemrograman Desktop (TINFCW242108)
-- Mitra       : Harum Sari "Tape Ketan Asli Cibeureum", Kuningan
-- DBMS        : MySQL 8 / MariaDB 10.x
-- Isi         : 11 tabel inti + 2 tabel pendukung (log_aktivitas, konfigurasi), 4 view,
--               data awal (akun 3 peran dan data master) dan data uji
-- Impor       : satu kali impor membuat seluruh basis data (tidak perlu skrip lain)
-- =====================================================================

DROP DATABASE IF EXISTS db_tapro;
CREATE DATABASE db_tapro
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE db_tapro;

-- ---------------------------------------------------------------------
-- 1. pengguna : akun yang dapat masuk ke aplikasi (3 peran: owner, admin, petugas)
-- ---------------------------------------------------------------------
CREATE TABLE pengguna (
    id_pengguna   INT          NOT NULL AUTO_INCREMENT,
    nama_lengkap  VARCHAR(100) NOT NULL,
    username      VARCHAR(30)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    peran         ENUM('owner','admin','petugas') NOT NULL,
    aktif         TINYINT(1)   NOT NULL DEFAULT 1,
    dibuat_pada   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_pengguna),
    UNIQUE KEY uq_pengguna_username (username)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. pemasok : penyedia bahan baku
-- ---------------------------------------------------------------------
CREATE TABLE pemasok (
    id_pemasok   INT          NOT NULL AUTO_INCREMENT,
    nama_pemasok VARCHAR(100) NOT NULL,
    no_telp      VARCHAR(20)  NULL,
    alamat       VARCHAR(255) NULL,
    PRIMARY KEY (id_pemasok)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. bahan_baku : data master bahan baku
-- ---------------------------------------------------------------------
CREATE TABLE bahan_baku (
    id_bahan     INT           NOT NULL AUTO_INCREMENT,
    nama_bahan   VARCHAR(80)   NOT NULL,
    satuan       VARCHAR(20)   NOT NULL,
    stok_minimum DECIMAL(10,2) NOT NULL DEFAULT 0,
    PRIMARY KEY (id_bahan),
    UNIQUE KEY uq_bahan_nama (nama_bahan),
    CONSTRAINT ck_bahan_stok_min CHECK (stok_minimum >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. produk : data master produk jadi
-- ---------------------------------------------------------------------
CREATE TABLE produk (
    id_produk   INT           NOT NULL AUTO_INCREMENT,
    nama_produk VARCHAR(80)   NOT NULL,
    satuan      VARCHAR(20)   NOT NULL,
    harga_jual  DECIMAL(12,2) NOT NULL DEFAULT 0,
    aktif       TINYINT(1)    NOT NULL DEFAULT 1,
    PRIMARY KEY (id_produk),
    UNIQUE KEY uq_produk_nama (nama_produk),
    CONSTRAINT ck_produk_harga CHECK (harga_jual >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 5. pembelian_bahan : pembelian bahan baku (menambah stok bahan)
-- ---------------------------------------------------------------------
CREATE TABLE pembelian_bahan (
    id_pembelian INT           NOT NULL AUTO_INCREMENT,
    tanggal      DATE          NOT NULL,
    id_bahan     INT           NOT NULL,
    id_pemasok   INT           NOT NULL,
    jumlah       DECIMAL(10,2) NOT NULL,
    harga_satuan DECIMAL(12,2) NOT NULL,
    id_pengguna  INT           NOT NULL,
    keterangan   VARCHAR(255)  NULL,
    PRIMARY KEY (id_pembelian),
    CONSTRAINT fk_pembelian_bahan   FOREIGN KEY (id_bahan)    REFERENCES bahan_baku (id_bahan)    ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pembelian_pemasok FOREIGN KEY (id_pemasok)  REFERENCES pemasok (id_pemasok)     ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pembelian_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna (id_pengguna)  ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_pembelian_jumlah CHECK (jumlah > 0),
    CONSTRAINT ck_pembelian_harga  CHECK (harga_satuan >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. produksi : header produksi (satu batch menghasilkan satu produk)
-- ---------------------------------------------------------------------
CREATE TABLE produksi (
    id_produksi   INT           NOT NULL AUTO_INCREMENT,
    kode_produksi VARCHAR(20)   NOT NULL,
    tanggal       DATE          NOT NULL,
    id_produk     INT           NOT NULL,
    jumlah_hasil  DECIMAL(10,2) NOT NULL,
    id_pengguna   INT           NOT NULL,
    catatan       VARCHAR(255)  NULL,
    PRIMARY KEY (id_produksi),
    UNIQUE KEY uq_produksi_kode (kode_produksi),
    CONSTRAINT fk_produksi_produk   FOREIGN KEY (id_produk)   REFERENCES produk (id_produk)       ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_produksi_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna (id_pengguna)   ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_produksi_hasil CHECK (jumlah_hasil > 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 7. produksi_bahan : detail bahan yang dipakai pada tiap produksi
--    harga_satuan disimpan sebagai harga saat dipakai (riwayat harga)
-- ---------------------------------------------------------------------
CREATE TABLE produksi_bahan (
    id_produksi   INT           NOT NULL,
    id_bahan      INT           NOT NULL,
    jumlah_dipakai DECIMAL(10,2) NOT NULL,
    harga_satuan  DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id_produksi, id_bahan),
    CONSTRAINT fk_prodbahan_produksi FOREIGN KEY (id_produksi) REFERENCES produksi (id_produksi) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_prodbahan_bahan    FOREIGN KEY (id_bahan)    REFERENCES bahan_baku (id_bahan)   ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_prodbahan_jumlah CHECK (jumlah_dipakai > 0),
    CONSTRAINT ck_prodbahan_harga  CHECK (harga_satuan >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. biaya_produksi : biaya non-bahan pada tiap produksi
-- ---------------------------------------------------------------------
CREATE TABLE biaya_produksi (
    id_biaya     INT           NOT NULL AUTO_INCREMENT,
    id_produksi  INT           NOT NULL,
    jenis_biaya  VARCHAR(50)   NOT NULL,
    jumlah_biaya DECIMAL(12,2) NOT NULL,
    keterangan   VARCHAR(255)  NULL,
    PRIMARY KEY (id_biaya),
    CONSTRAINT fk_biaya_produksi FOREIGN KEY (id_produksi) REFERENCES produksi (id_produksi) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT ck_biaya_jumlah CHECK (jumlah_biaya >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 9. penjualan : header transaksi penjualan
--    status 'dipesan' = pre-order, 'batal' = pembatalan/retur
-- ---------------------------------------------------------------------
CREATE TABLE penjualan (
    id_penjualan  INT          NOT NULL AUTO_INCREMENT,
    no_transaksi  VARCHAR(20)  NOT NULL,
    tanggal       DATE         NOT NULL,
    nama_pembeli  VARCHAR(100) NULL,
    metode_bayar  ENUM('tunai','transfer') NOT NULL DEFAULT 'tunai',
    jumlah_bayar  DECIMAL(14,2) NULL,
    status        ENUM('dipesan','selesai','batal') NOT NULL DEFAULT 'selesai',
    tanggal_ambil DATE         NULL,
    id_pengguna   INT          NOT NULL,
    PRIMARY KEY (id_penjualan),
    UNIQUE KEY uq_penjualan_no (no_transaksi),
    CONSTRAINT fk_penjualan_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna (id_pengguna) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 10. penjualan_detail : rincian item pada tiap penjualan
--     subtotal adalah kolom turunan (virtual) agar tidak ada redundansi
-- ---------------------------------------------------------------------
CREATE TABLE penjualan_detail (
    id_detail    INT           NOT NULL AUTO_INCREMENT,
    id_penjualan INT           NOT NULL,
    id_produk    INT           NOT NULL,
    jumlah       DECIMAL(10,2) NOT NULL,
    harga_satuan DECIMAL(12,2) NOT NULL,
    subtotal     DECIMAL(14,2) AS (jumlah * harga_satuan) VIRTUAL,
    PRIMARY KEY (id_detail),
    UNIQUE KEY uq_detail_item (id_penjualan, id_produk),
    CONSTRAINT fk_detail_penjualan FOREIGN KEY (id_penjualan) REFERENCES penjualan (id_penjualan) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_detail_produk    FOREIGN KEY (id_produk)    REFERENCES produk (id_produk)       ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_detail_jumlah CHECK (jumlah > 0),
    CONSTRAINT ck_detail_harga  CHECK (harga_satuan >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 11. produk_rusak : produk gagal/rusak (mengurangi stok produk)
-- ---------------------------------------------------------------------
CREATE TABLE produk_rusak (
    id_rusak    INT           NOT NULL AUTO_INCREMENT,
    tanggal     DATE          NOT NULL,
    id_produk   INT           NOT NULL,
    id_produksi INT           NULL,
    jumlah      DECIMAL(10,2) NOT NULL,
    penyebab    VARCHAR(150)  NULL,
    id_pengguna INT           NOT NULL,
    PRIMARY KEY (id_rusak),
    CONSTRAINT fk_rusak_produk   FOREIGN KEY (id_produk)   REFERENCES produk (id_produk)      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_rusak_produksi FOREIGN KEY (id_produksi) REFERENCES produksi (id_produksi)  ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_rusak_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna (id_pengguna)  ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_rusak_jumlah CHECK (jumlah > 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 12. log_aktivitas : jejak audit (login, logout, login gagal, perubahan data penting)
-- ---------------------------------------------------------------------
CREATE TABLE log_aktivitas (
    id_log      BIGINT       NOT NULL AUTO_INCREMENT,
    waktu       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_pengguna INT          NULL,
    username    VARCHAR(30)  NULL,
    aksi        VARCHAR(30)  NOT NULL,
    keterangan  VARCHAR(255) NULL,
    PRIMARY KEY (id_log),
    KEY idx_log_waktu (waktu),
    KEY idx_log_aksi (aksi),
    CONSTRAINT fk_log_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna (id_pengguna)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 13. konfigurasi : pengaturan aplikasi (identitas usaha pada kop laporan dan struk)
-- ---------------------------------------------------------------------
CREATE TABLE konfigurasi (
    kunci VARCHAR(40)  NOT NULL,
    nilai VARCHAR(255) NOT NULL DEFAULT '',
    PRIMARY KEY (kunci)
) ENGINE=InnoDB;

-- =====================================================================
-- VIEW (nilai turunan dihitung dari tabel, tidak disimpan di kolom)
-- =====================================================================

-- Stok bahan = total pembelian - total pemakaian produksi
CREATE VIEW v_stok_bahan AS
SELECT b.id_bahan,
       b.nama_bahan,
       b.satuan,
       b.stok_minimum,
       COALESCE((SELECT SUM(p.jumlah) FROM pembelian_bahan p WHERE p.id_bahan = b.id_bahan), 0)
     - COALESCE((SELECT SUM(pb.jumlah_dipakai) FROM produksi_bahan pb WHERE pb.id_bahan = b.id_bahan), 0)
       AS stok_saat_ini
FROM bahan_baku b;

-- Stok produk = hasil produksi - penjualan (dipesan/selesai) - produk rusak
CREATE VIEW v_stok_produk AS
SELECT pr.id_produk,
       pr.nama_produk,
       pr.satuan,
       COALESCE((SELECT SUM(x.jumlah_hasil) FROM produksi x WHERE x.id_produk = pr.id_produk), 0)
     - COALESCE((SELECT SUM(d.jumlah)
                 FROM penjualan_detail d
                 JOIN penjualan j ON j.id_penjualan = d.id_penjualan
                 WHERE d.id_produk = pr.id_produk AND j.status <> 'batal'), 0)
     - COALESCE((SELECT SUM(r.jumlah) FROM produk_rusak r WHERE r.id_produk = pr.id_produk), 0)
       AS stok_saat_ini
FROM produk pr;

-- Total nilai tiap transaksi penjualan
CREATE VIEW v_total_penjualan AS
SELECT j.id_penjualan,
       j.no_transaksi,
       j.tanggal,
       j.nama_pembeli,
       j.metode_bayar,
       j.status,
       COALESCE(SUM(d.subtotal), 0) AS total_penjualan
FROM penjualan j
LEFT JOIN penjualan_detail d ON d.id_penjualan = j.id_penjualan
GROUP BY j.id_penjualan, j.no_transaksi, j.tanggal, j.nama_pembeli, j.metode_bayar, j.status;

-- Biaya tiap produksi = biaya bahan + biaya lain
CREATE VIEW v_biaya_produksi AS
SELECT p.id_produksi,
       p.kode_produksi,
       p.tanggal,
       p.id_produk,
       p.jumlah_hasil,
       COALESCE((SELECT SUM(pb.jumlah_dipakai * pb.harga_satuan)
                 FROM produksi_bahan pb WHERE pb.id_produksi = p.id_produksi), 0) AS biaya_bahan,
       COALESCE((SELECT SUM(bp.jumlah_biaya)
                 FROM biaya_produksi bp WHERE bp.id_produksi = p.id_produksi), 0) AS biaya_lain,
       COALESCE((SELECT SUM(pb.jumlah_dipakai * pb.harga_satuan)
                 FROM produksi_bahan pb WHERE pb.id_produksi = p.id_produksi), 0)
     + COALESCE((SELECT SUM(bp.jumlah_biaya)
                 FROM biaya_produksi bp WHERE bp.id_produksi = p.id_produksi), 0) AS total_biaya
FROM produksi p;

-- =====================================================================
-- DATA AWAL
-- =====================================================================

-- Akun awal. Kata sandi disimpan sebagai hash BCrypt (bukan teks biasa).
--   admin   / admin123     (peran admin = Admin IT)
--   petugas / petugas123   (peran petugas = Petugas/Kasir)
--   owner   / owner123     (peran owner = Owner, ditambahkan setelah akun uji agar id akun uji tetap)
-- Segera ganti kata sandi setelah aplikasi dipakai sungguhan.
INSERT INTO pengguna (nama_lengkap, username, password_hash, peran) VALUES
('Irfan Maulana',  'admin',   '$2a$10$TNQSUICyZAstt1BnGSZzqenim.DGS2IJKoYQDUubV1/w3K1DVEnYq', 'admin'),
('Rina Marlina',   'petugas', '$2a$10$bPABt7mRruCkoMbzwwIL7uLSUV75fMkTuQBRiaiT4kbBcIznxD4x6', 'petugas');

-- Data master awal. Harga jual diisi 0 karena harga resmi belum diketahui;
-- ubah lewat aplikasi (modul Data Produk) setelah ada data dari mitra.
INSERT INTO bahan_baku (nama_bahan, satuan) VALUES
('Beras Ketan',     'kg'),
('Ragi Tape',       'gram'),
('Daun Pembungkus', 'lembar'),
('Singkong',        'kg');

INSERT INTO produk (nama_produk, satuan, harga_jual) VALUES
('Tape Ketan',   'bungkus', 0),
('Kecimpring',   'bungkus', 0),
('Gemblong',     'bungkus', 0),
('Minuman Jeruk','botol',   0);

-- =====================================================================
-- DATA CONTOH TAHAP 2 (pemasok, pembeli, dan transaksi adalah data contoh yang realistis untuk pengujian dan
-- presentasi; ganti harga, pemasok, dan nama pemilik dengan data asli mitra bila sudah tersedia)
-- Jumlah baris: pengguna +2 (petugas2 dan owner), pemasok 3, pembelian_bahan 5, produksi 3, produksi_bahan 6,
-- biaya_produksi 3, produk_rusak 2, penjualan 4, penjualan_detail 6
-- =====================================================================
UPDATE produk SET harga_jual = 10000 WHERE nama_produk = 'Tape Ketan';
UPDATE produk SET harga_jual = 8000  WHERE nama_produk = 'Kecimpring';
UPDATE produk SET harga_jual = 7000  WHERE nama_produk = 'Gemblong';
UPDATE produk SET harga_jual = 5000  WHERE nama_produk = 'Minuman Jeruk';
UPDATE bahan_baku SET stok_minimum = 5  WHERE nama_bahan = 'Beras Ketan';
UPDATE bahan_baku SET stok_minimum = 50 WHERE nama_bahan = 'Ragi Tape';
UPDATE bahan_baku SET stok_minimum = 20 WHERE nama_bahan = 'Daun Pembungkus';
UPDATE bahan_baku SET stok_minimum = 5  WHERE nama_bahan = 'Singkong';

-- Akun nonaktif (pegawai yang sudah tidak bertugas) untuk menguji penolakan login (kata sandi: petugas123)
INSERT INTO pengguna (nama_lengkap, username, password_hash, peran, aktif) VALUES
('Ade Supriatna', 'petugas2', '$2a$10$bPABt7mRruCkoMbzwwIL7uLSUV75fMkTuQBRiaiT4kbBcIznxD4x6', 'petugas', 0);

-- Akun Owner (hash BCrypt). Ditaruh setelah akun lain agar id 1-3 tidak bergeser.
INSERT INTO pengguna (nama_lengkap, username, password_hash, peran) VALUES
('Pemilik Usaha', 'owner', '$2a$10$XZWEOu89akyqbfj41avi/eEOIE4lBCzt/DuXoSn/tMaGHOlVw23QO', 'owner');

-- Identitas usaha untuk kop laporan dan struk (dapat diubah Admin IT lewat menu Sistem > Konfigurasi).
INSERT INTO konfigurasi (kunci, nilai) VALUES
('nama_usaha',    'Harum Sari - Tape Ketan Asli Cibeureum'),
('alamat_usaha',  'Kuningan, Jawa Barat'),
('telepon_usaha', ''),
('lokasi_mysqldump', '');

INSERT INTO pemasok (nama_pemasok, no_telp, alamat) VALUES
('Toko Bahan Pokok H. Tarmudi', '0232-8871945', 'Jl. Siliwangi No. 58, Kuningan'),
('Bu Eha (Penjual Daun Pisang)', '0813-2245-6718', 'Pasar Kepuh, Kuningan'),
('Pak Ujang Rohmat (Petani Singkong)', NULL, 'Desa Cibeureum, Kecamatan Kuningan');

INSERT INTO pembelian_bahan (tanggal, id_bahan, id_pemasok, jumlah, harga_satuan, id_pengguna, keterangan) VALUES
('2026-11-16', 1, 1, 30,  15000, 2, 'Stok awal bulan'),
('2026-11-16', 2, 1, 200, 200,   2, NULL),
('2026-11-16', 3, 2, 150, 300,   2, 'Daun pisang pilihan'),
('2026-11-17', 4, 3, 20,  4000,  2, 'Panen pagi'),
('2026-11-18', 1, 1, 10,  15500, 2, 'Tambahan untuk pesanan akhir pekan');

INSERT INTO produksi (kode_produksi, tanggal, id_produk, jumlah_hasil, id_pengguna, catatan) VALUES
('PRD-001', '2026-11-17', 1, 40, 2, 'Fermentasi tiga hari'),
('PRD-002', '2026-11-18', 2, 30, 2, NULL),
('PRD-003', '2026-11-19', 3, 24, 2, 'Pesanan akhir pekan');

INSERT INTO produksi_bahan (id_produksi, id_bahan, jumlah_dipakai, harga_satuan) VALUES
(1, 1, 12, 15000), (1, 2, 60, 200), (1, 3, 40, 300),
(2, 4, 10, 4000),
(3, 1, 6, 15000),  (3, 3, 30, 300);

INSERT INTO biaya_produksi (id_produksi, jenis_biaya, jumlah_biaya, keterangan) VALUES
(1, 'Gas', 25000, 'Gas elpiji 3 kg'), (1, 'Tenaga kerja', 50000, 'Upah dua pekerja harian'), (2, 'Gas', 20000, 'Gas elpiji 3 kg');

INSERT INTO produk_rusak (tanggal, id_produk, id_produksi, jumlah, penyebab, id_pengguna) VALUES
('2026-11-19', 1, 1, 2, 'Gagal fermentasi', 2),
('2026-11-20', 2, 2, 1, 'Gosong', 2);

INSERT INTO penjualan (no_transaksi, tanggal, nama_pembeli, metode_bayar, status, tanggal_ambil, id_pengguna) VALUES
('TRX-20261119-001', '2026-11-19', 'Ibu Dewi Anggraeni',        'tunai',    'selesai', NULL,         2),
('TRX-20261119-002', '2026-11-19', 'Toko Oleh-Oleh Linggarjati', 'transfer', 'dipesan', '2026-11-22', 2),
('TRX-20261120-001', '2026-11-20', NULL,                         'tunai',    'selesai', NULL,         2),
('TRX-20261120-002', '2026-11-20', 'Ibu Yuli Kurniasih',         'tunai',    'batal',   NULL,         2);

INSERT INTO penjualan_detail (id_penjualan, id_produk, jumlah, harga_satuan) VALUES
(1, 1, 10, 10000), (1, 2, 5, 8000), (2, 1, 12, 10000), (3, 3, 8, 7000), (3, 1, 4, 10000), (4, 1, 5, 10000);
