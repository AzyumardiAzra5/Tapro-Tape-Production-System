package com.tapro;

import com.tapro.dao.BahanBakuDao;
import com.tapro.dao.KonfigurasiDao;
import com.tapro.dao.LaporanDao;
import com.tapro.dao.LogDao;
import com.tapro.dao.PembelianDao;
import com.tapro.dao.ProduksiDao;
import com.tapro.dao.RusakDao;
import com.tapro.model.BiayaProduksi;
import com.tapro.model.PembelianBahan;
import com.tapro.model.Produksi;
import com.tapro.model.ProduksiBahan;
import com.tapro.model.ProdukRusak;
import com.tapro.util.Session;
import java.util.Map;
import com.tapro.dao.DaoException;
import com.tapro.dao.PemasokDao;
import com.tapro.dao.PenggunaDao;
import com.tapro.dao.PenjualanDao;
import com.tapro.dao.ProdukDao;
import com.tapro.model.BahanBaku;
import com.tapro.model.Pemasok;
import com.tapro.model.Pengguna;
import com.tapro.model.Penjualan;
import com.tapro.model.PenjualanDetail;
import com.tapro.model.Produk;
import com.tapro.util.DBConnection;
import com.tapro.util.PasswordUtil;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JTextField;

/**
 * Uji fungsi mandiri Tahap 2: menjalankan lapisan Model dan DAO terhadap basis data db_tapro
 * (yang sudah berisi data uji) dan mencetak hasil LULUS atau GAGAL untuk setiap skenario.
 * Jalankan dengan: java -cp ... com.tapro.UjiFungsiMandiri
 */
public class UjiFungsiMandiri {

    private static int lulus;
    private static int gagal;

    private static void cek(String kode, String skenario, boolean hasil) {
        System.out.printf("[%s] %s  %s%n", hasil ? "LULUS" : "GAGAL", kode, skenario);
        if (hasil) {
            lulus++;
        } else {
            gagal++;
        }
    }

    /** Menjalankan aksi yang diharapkan melempar DaoException berisi potongan pesan tertentu. */
    private static boolean menolakDao(Runnable aksi, String potonganPesan) {
        try {
            aksi.run();
            return false;
        } catch (DaoException e) {
            return e.getMessage().contains(potonganPesan);
        }
    }

    private static boolean menolakValidasi(Runnable aksi, String potonganPesan) {
        try {
            aksi.run();
            return false;
        } catch (ValidationException e) {
            return e.getMessage().contains(potonganPesan);
        }
    }

    /** Mensimulasikan login: memasang sesi pengguna (tanpa UI). */
    private static void masuk(String username) {
        Session.masuk(new PenggunaDao().cariByUsername(username));
    }

    private static long hitung(String tabel) throws Exception {
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement("SELECT COUNT(*) FROM " + tabel);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static BigDecimal stokProduk(ProdukDao dao, int id) {
        for (Produk p : dao.cari("", null)) {
            if (p.getIdProduk() == id) {
                return p.getStokSaatIni();
            }
        }
        return null;
    }

    private static Penjualan buatPenjualan(LocalDate tgl, String status, Object[][] item) {
        Penjualan p = new Penjualan();
        p.setTanggal(tgl);
        p.setNamaPembeli("Uji Otomatis");
        p.setStatus(status);
        if ("dipesan".equals(status)) {
            p.setTanggalAmbil(tgl.plusDays(2));
        }
        p.setIdPengguna(2);
        for (Object[] i : item) {
            PenjualanDetail d = new PenjualanDetail();
            d.setIdProduk((Integer) i[0]);
            d.setJumlah(new BigDecimal(i[1].toString()));
            d.setHargaSatuan(new BigDecimal(i[2].toString()));
            p.getDetail().add(d);
        }
        if ("selesai".equals(status)) {
            p.setJumlahBayar(new BigDecimal("1000000"));      // tunai: uang diterima
        }
        return p;
    }

    public static void main(String[] args) throws Exception {
        PenggunaDao penggunaDao = new PenggunaDao();
        PemasokDao pemasokDao = new PemasokDao();
        BahanBakuDao bahanDao = new BahanBakuDao();
        ProdukDao produkDao = new ProdukDao();
        PenjualanDao penjualanDao = new PenjualanDao();

        System.out.println("=== UJI FUNGSI MANDIRI TAPRO (tiga peran) ===");

        // ---------------- KF-01 Login ----------------
        Pengguna admin = penggunaDao.cariByUsername("admin");
        cek("U-01", "KF-01 Login admin dengan kata sandi benar diterima",
                admin != null && admin.isAktif() && admin.isAdmin() && PasswordUtil.verifikasi("admin123", admin.getPasswordHash()));
        cek("U-02", "KF-01 Kata sandi salah ditolak", !PasswordUtil.verifikasi("salah123", admin.getPasswordHash()));
        Pengguna petugas = penggunaDao.cariByUsername("petugas");
        cek("U-03", "KF-01 Login petugas berperan petugas (bukan admin)", petugas != null && !petugas.isAdmin());
        Pengguna nonaktif = penggunaDao.cariByUsername("petugas2");
        cek("U-04", "KF-01 Akun nonaktif terdeteksi sehingga tidak dapat masuk", nonaktif != null && !nonaktif.isAktif());
        cek("U-05", "KNF-01 Kata sandi tersimpan sebagai hash BCrypt, bukan teks biasa",
                admin.getPasswordHash().startsWith("$2a$") && !admin.getPasswordHash().contains("admin123"));
        cek("U-06", "KNF-02 Masukan SQL injection pada username diperlakukan sebagai data biasa",
                penggunaDao.cariByUsername("' OR '1'='1") == null);

        masuk("admin");                                   // Admin IT: pengguna dan data master

        // ---------------- KF-02 Pengguna ----------------
        Pengguna baru = new Pengguna();
        baru.setNamaLengkap("Pengguna Uji");
        baru.setUsername("pengguna_uji");
        baru.setPasswordBaru("sandi1234");
        baru.setPeran("petugas");
        penggunaDao.tambah(baru);
        List<Pengguna> hasil = penggunaDao.cari("pengguna_uji", null);
        cek("U-07", "KF-02 Tambah pengguna: tersimpan dan sandi di-hash",
                hasil.size() == 1 && hasil.get(0).getPasswordHash().startsWith("$2a$")
                        && PasswordUtil.verifikasi("sandi1234", hasil.get(0).getPasswordHash()));
        Pengguna uji = hasil.get(0);
        uji.setPeran("admin");
        uji.setPasswordBaru("");
        penggunaDao.ubah(uji);
        Pengguna sesudah = penggunaDao.cariByUsername("pengguna_uji");
        cek("U-08", "KF-02 Ubah pengguna: peran berubah dan sandi lama tetap berlaku",
                sesudah.isAdmin() && PasswordUtil.verifikasi("sandi1234", sesudah.getPasswordHash()));
        cek("U-09", "KF-02 Filter peran menampilkan hanya admin",
                penggunaDao.cari("", "admin").stream().allMatch(Pengguna::isAdmin));
        Pengguna kembar = new Pengguna();
        kembar.setNamaLengkap("Kembar");
        kembar.setUsername("pengguna_uji");
        kembar.setPasswordBaru("abcdef");
        kembar.setPeran("petugas");
        cek("U-10", "KF-02 Username kembar ditolak", menolakDao(() -> penggunaDao.tambah(kembar), "unik"));
        penggunaDao.hapus(uji.getIdPengguna());
        cek("U-11", "KF-02 Hapus pengguna: data hilang", penggunaDao.cariByUsername("pengguna_uji") == null);
        cek("U-12", "KF-02 Pengguna yang sudah punya transaksi tidak dapat dihapus",
                menolakDao(() -> penggunaDao.hapus(2), "masih dipakai"));

        // ---------------- KF-03 Pemasok ----------------
        Pemasok pm = new Pemasok();
        pm.setNamaPemasok("Pemasok Uji Otomatis");
        pm.setNoTelp("0812-1111-2222");
        pemasokDao.tambah(pm);
        List<Pemasok> pmHasil = pemasokDao.cari("Uji Otomatis", null);
        cek("U-13", "KF-03 Tambah dan cari pemasok", pmHasil.size() == 1);
        Pemasok pmUbah = pmHasil.get(0);
        pmUbah.setAlamat("Alamat uji");
        pemasokDao.ubah(pmUbah);
        cek("U-14", "KF-03 Ubah pemasok", "Alamat uji".equals(pemasokDao.cari("Uji Otomatis", null).get(0).getAlamat()));
        pemasokDao.hapus(pmUbah.getIdPemasok());
        cek("U-15", "KF-03 Hapus pemasok", pemasokDao.cari("Uji Otomatis", null).isEmpty());
        cek("U-16", "KF-03 Pemasok yang dipakai pembelian tidak dapat dihapus",
                menolakDao(() -> pemasokDao.hapus(1), "masih dipakai"));

        // ---------------- KF-04 Bahan baku ----------------
        BahanBaku bb = new BahanBaku();
        bb.setNamaBahan("Bahan Uji Otomatis");
        bb.setSatuan("kg");
        bb.setStokMinimum(new BigDecimal("2.5"));
        bahanDao.tambah(bb);
        List<BahanBaku> bbHasil = bahanDao.cari("Uji Otomatis", null);
        cek("U-17", "KF-04 Tambah bahan baku: stok awal 0 dari view", bbHasil.size() == 1 && bbHasil.get(0).getStokSaatIni().signum() == 0);
        BahanBaku bbUbah = bbHasil.get(0);
        bbUbah.setSatuan("gram");
        bahanDao.ubah(bbUbah);
        cek("U-18", "KF-04 Ubah bahan baku dan filter satuan",
                bahanDao.cari("Uji Otomatis", "gram").size() == 1 && bahanDao.cari("Uji Otomatis", "kg").isEmpty());
        cek("U-19", "KF-04 Nama bahan kembar ditolak", menolakDao(() -> bahanDao.tambah(bbUbah), "unik"));
        bahanDao.hapus(bbUbah.getIdBahan());
        cek("U-20", "KF-04 Hapus bahan baku", bahanDao.cari("Uji Otomatis", null).isEmpty());
        cek("U-21", "KF-04 Bahan baku yang dipakai transaksi tidak dapat dihapus",
                menolakDao(() -> bahanDao.hapus(1), "masih dipakai"));
        cek("U-22", "KF-12 Stok bahan dihitung dari view (Beras Ketan = 22)",
                bahanDao.cari("Beras Ketan", null).get(0).getStokSaatIni().compareTo(new BigDecimal("22")) == 0);

        // ---------------- KF-05 Produk ----------------
        Produk pr = new Produk();
        pr.setNamaProduk("Produk Uji Otomatis");
        pr.setSatuan("buah");
        pr.setHargaJual(new BigDecimal("3500"));
        pr.setAktif(false);
        produkDao.tambah(pr);
        List<Produk> prHasil = produkDao.cari("Uji Otomatis", "Nonaktif");
        cek("U-23", "KF-05 Tambah produk dan filter status Nonaktif", prHasil.size() == 1 && produkDao.cari("Uji Otomatis", "Aktif").isEmpty());
        Produk prUbah = prHasil.get(0);
        prUbah.setAktif(true);
        prUbah.setHargaJual(new BigDecimal("4000"));
        produkDao.ubah(prUbah);
        cek("U-24", "KF-05 Ubah produk: aktif dan harga baru",
                produkDao.cari("Uji Otomatis", "Aktif").get(0).getHargaJual().compareTo(new BigDecimal("4000")) == 0);
        cek("U-25", "KF-05 Nama produk kembar ditolak", menolakDao(() -> produkDao.tambah(prUbah), "unik"));
        produkDao.hapus(prUbah.getIdProduk());
        cek("U-26", "KF-05 Hapus produk", produkDao.cari("Uji Otomatis", null).isEmpty());
        cek("U-27", "KF-05 Produk yang sudah terjual tidak dapat dihapus",
                menolakDao(() -> produkDao.hapus(1), "masih dipakai"));

        // ---------------- Validasi masukan ----------------
        cek("U-28", "Validasi: kolom wajib kosong ditolak",
                menolakValidasi(() -> Validator.wajib(new JTextField(""), "Nama bahan"), "wajib diisi"));
        cek("U-29", "Validasi: angka berisi huruf ditolak",
                menolakValidasi(() -> Validator.angkaPositif(new JTextField("abc"), "Jumlah"), "harus berupa angka"));
        cek("U-30", "Validasi: angka nol ditolak untuk jumlah",
                menolakValidasi(() -> Validator.angkaPositif(new JTextField("0"), "Jumlah"), "lebih dari 0"));
        cek("U-31", "Validasi: tanggal tidak ada di kalender ditolak",
                menolakValidasi(() -> Validator.tanggal(new JTextField("31-02-2026"), "Tanggal"), "tanggal yang valid"));
        cek("U-32", "Validasi: panjang teks melebihi batas ditolak",
                menolakValidasi(() -> Validator.wajibMaks(new JTextField("x".repeat(81)), "Nama bahan", 80), "maksimal 80"));
        cek("U-33", "Validasi: tanggal benar diterima", LocalDate.of(2026, 11, 10).equals(Validator.tanggal(new JTextField("10-11-2026"), "Tanggal")));

        masuk("petugas");                                 // Petugas/Kasir: transaksi penjualan

        // ---------------- KF-09 Penjualan master-detail ----------------
        BigDecimal tapeAwal = stokProduk(produkDao, 1);
        BigDecimal gemblongAwal = stokProduk(produkDao, 3);
        long jmlHeaderAwal = hitung("penjualan");
        long jmlDetailAwal = hitung("penjualan_detail");
        LocalDate tgl = LocalDate.of(2026, 11, 10);

        Penjualan p1 = buatPenjualan(tgl, "selesai", new Object[][]{{1, 2, 10000}, {3, 3, 7000}});
        penjualanDao.simpan(p1);
        cek("U-34", "KF-09 Simpan penjualan: nomor transaksi berformat TRX-yyyymmdd-nnn", "TRX-20261110-001".equals(p1.getNoTransaksi()));
        cek("U-35", "KF-09 Header dan 2 detail tersimpan sekaligus",
                hitung("penjualan") == jmlHeaderAwal + 1 && hitung("penjualan_detail") == jmlDetailAwal + 2);
        cek("U-36", "KF-09 Total transaksi dihitung benar (2 x 10.000 + 3 x 7.000 = 41.000)",
                penjualanDao.totalDari(p1.getIdPenjualan()).compareTo(new BigDecimal("41000")) == 0
                        && penjualanDao.cari("TRX-20261110-001", null).get(0).getTotal().compareTo(new BigDecimal("41000")) == 0);
        cek("U-37", "KF-12 Stok berkurang otomatis (Tape -2, Gemblong -3)",
                stokProduk(produkDao, 1).compareTo(tapeAwal.subtract(new BigDecimal("2"))) == 0
                        && stokProduk(produkDao, 3).compareTo(gemblongAwal.subtract(new BigDecimal("3"))) == 0);

        Penjualan p2 = buatPenjualan(tgl, "dipesan", new Object[][]{{2, 4, 8000}});
        penjualanDao.simpan(p2);
        cek("U-38", "KF-09 Nomor transaksi berikutnya pada hari yang sama bertambah (002)", "TRX-20261110-002".equals(p2.getNoTransaksi()));

        // ---------------- KNF-04 Stok dan rollback ----------------
        long headerSebelum = hitung("penjualan");
        long detailSebelum = hitung("penjualan_detail");
        BigDecimal stokSebelum = stokProduk(produkDao, 1);
        Penjualan melebihi = buatPenjualan(tgl, "selesai", new Object[][]{{1, 1000, 10000}});
        cek("U-39", "KF-09 Jumlah melebihi stok ditolak dengan pesan stok",
                menolakDao(() -> penjualanDao.simpan(melebihi), "tidak mencukupi"));
        cek("U-40", "KNF-04 Penolakan stok tidak meninggalkan data (header dan detail tetap)",
                hitung("penjualan") == headerSebelum && hitung("penjualan_detail") == detailSebelum);
        Penjualan tanpaStok = buatPenjualan(tgl, "selesai", new Object[][]{{4, 1, 5000}});
        cek("U-41", "KF-09 Produk berstok 0 (Minuman Jeruk) tidak dapat dijual",
                menolakDao(() -> penjualanDao.simpan(tanpaStok), "tidak mencukupi"));

        // Detail ganda pada produk yang sama melanggar kunci unik SETELAH header dan detail pertama tersimpan -> harus rollback
        Penjualan ganda = buatPenjualan(tgl, "selesai", new Object[][]{{1, 1, 10000}, {1, 1, 10000}});
        cek("U-42", "KNF-04 Kegagalan di tengah penyimpanan memicu rollback (pesan kesalahan tampil)",
                menolakDao(() -> penjualanDao.simpan(ganda), "unik"));
        cek("U-43", "KNF-04 Setelah rollback tidak ada header maupun detail yang tersisa, stok tidak berubah",
                hitung("penjualan") == headerSebelum && hitung("penjualan_detail") == detailSebelum
                        && stokProduk(produkDao, 1).compareTo(stokSebelum) == 0);

        // ---------------- KF-10 Status penjualan ----------------
        BigDecimal kecimpringSebelumBatal = stokProduk(produkDao, 2);
        penjualanDao.ubahStatus(p2.getIdPenjualan(), "batal");
        cek("U-44", "KF-10 Status dipesan -> batal: stok kembali tersedia",
                stokProduk(produkDao, 2).compareTo(kecimpringSebelumBatal.add(new BigDecimal("4"))) == 0);
        cek("U-45", "KF-10 Transaksi batal tidak dapat diubah lagi",
                menolakDao(() -> penjualanDao.ubahStatus(p2.getIdPenjualan(), "selesai"), "tidak dapat diubah"));
        Penjualan p3 = buatPenjualan(tgl, "dipesan", new Object[][]{{2, 1, 8000}});
        penjualanDao.simpan(p3);
        penjualanDao.ubahStatus(p3.getIdPenjualan(), "selesai");
        cek("U-46", "KF-10 Status dipesan -> selesai", "selesai".equals(penjualanDao.cari(p3.getNoTransaksi(), null).get(0).getStatus()));
        cek("U-47", "KF-10 Pencarian riwayat dengan filter status",
                penjualanDao.cari("", "batal").stream().allMatch(x -> "batal".equals(x.getStatus())) && !penjualanDao.cari("", "batal").isEmpty());

        // ---------------- bersihkan data uji yang dibuat pengujian ----------------
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(
                "DELETE FROM penjualan WHERE no_transaksi LIKE 'TRX-20261110-%'")) {
            ps.executeUpdate();
        }
        cek("U-48", "Pembersihan: data uji pengujian dihapus, jumlah penjualan kembali ke awal", hitung("penjualan") == jmlHeaderAwal);


        // =====================================================================
        //                    TIGA PERAN DAN MODUL TAMBAHAN
        // =====================================================================
        Pengguna owner = penggunaDao.cariByUsername("owner");
        cek("U-49", "ROLE Akun Owner ada, aktif, berperan owner, sandi BCrypt",
                owner != null && owner.isOwner() && owner.isAktif() && PasswordUtil.verifikasi("owner123", owner.getPasswordHash()));

        // --- otorisasi pada proses (bukan hanya menu)
        masuk("admin");
        Penjualan olehAdmin = buatPenjualan(tgl, "selesai", new Object[][]{{1, 1, 10000}});
        cek("U-50", "ROLE Admin IT tidak dapat mencatat penjualan", menolakDao(() -> penjualanDao.simpan(olehAdmin), "tidak memiliki hak"));
        cek("U-51", "ROLE Admin IT tidak dapat melihat riwayat penjualan", menolakDao(() -> penjualanDao.cari("", null), "tidak memiliki hak"));
        masuk("owner");
        Penjualan olehOwner = buatPenjualan(tgl, "selesai", new Object[][]{{1, 1, 10000}});
        cek("U-52", "ROLE Owner tidak dapat mencatat penjualan", menolakDao(() -> penjualanDao.simpan(olehOwner), "tidak memiliki hak"));
        cek("U-53", "ROLE Owner tidak dapat mengelola pengguna", menolakDao(() -> penggunaDao.cari("", null), "tidak memiliki hak"));
        masuk("petugas");
        cek("U-54", "ROLE Petugas tidak dapat mengelola pengguna", menolakDao(() -> penggunaDao.cari("", null), "tidak memiliki hak"));
        Produk px = new Produk();
        px.setNamaProduk("Produk Ditolak");
        px.setSatuan("buah");
        cek("U-55", "ROLE Petugas tidak dapat mengubah data master produk", menolakDao(() -> produkDao.tambah(px), "tidak memiliki hak"));
        cek("U-56", "ROLE Petugas tidak dapat membaca konfigurasi untuk diubah",
                menolakDao(() -> new KonfigurasiDao().simpan(Map.of("nama_usaha", "X")), "tidak memiliki hak"));
        cek("U-57", "ROLE Petugas tidak dapat membuka laporan Owner",
                menolakDao(() -> new LaporanDao().persediaan(), "tidak memiliki hak"));
        cek("U-58", "ROLE Petugas tidak dapat membuka log audit",
                menolakDao(() -> new LogDao().cari("", null, null, null, 10), "tidak memiliki hak"));

        // transaksi milik pengguna lain (dibuat langsung lewat SQL sebagai id 1)
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(
                "INSERT INTO penjualan (no_transaksi, tanggal, nama_pembeli, metode_bayar, status, id_pengguna) "
                        + "VALUES ('TRX-UJI-LAIN', '2026-11-10', 'Pembeli Lain', 'tunai', 'dipesan', 1)")) {
            ps.executeUpdate();
        }
        int idLain;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(
                "SELECT id_penjualan FROM penjualan WHERE no_transaksi = 'TRX-UJI-LAIN'"); ResultSet rs = ps.executeQuery()) {
            rs.next();
            idLain = rs.getInt(1);
        }
        cek("U-59", "ROLE Petugas hanya melihat transaksinya sendiri (transaksi pengguna lain tidak tampil)",
                penjualanDao.cari("TRX-UJI-LAIN", null).isEmpty());
        cek("U-60", "ROLE Petugas tidak dapat mengubah status transaksi milik petugas lain",
                menolakDao(() -> penjualanDao.ubahStatus(idLain, "batal"), "petugas lain"));
        masuk("owner");
        cek("U-61", "ROLE Owner melihat seluruh transaksi (termasuk milik pengguna lain)",
                penjualanDao.cari("TRX-UJI-LAIN", null).size() == 1);
        cek("U-62", "ROLE Owner tidak dapat mengubah status transaksi",
                menolakDao(() -> penjualanDao.ubahStatus(idLain, "batal"), "tidak memiliki hak"));
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(
                "DELETE FROM penjualan WHERE no_transaksi = 'TRX-UJI-LAIN'")) {
            ps.executeUpdate();
        }

        // --- pembayaran dan harga dikunci
        masuk("petugas");
        Penjualan kurang = buatPenjualan(tgl, "selesai", new Object[][]{{1, 1, 10000}});
        kurang.setJumlahBayar(new BigDecimal("5000"));
        cek("U-63", "PAY Uang diterima kurang dari total ditolak", menolakDao(() -> penjualanDao.simpan(kurang), "kurang dari total"));
        Penjualan tanpaBayar = buatPenjualan(tgl, "selesai", new Object[][]{{1, 1, 10000}});
        tanpaBayar.setJumlahBayar(null);
        cek("U-64", "PAY Pembayaran tunai tanpa uang diterima ditolak", menolakDao(() -> penjualanDao.simpan(tanpaBayar), "uang yang diterima"));
        Penjualan hargaCurang = buatPenjualan(tgl, "selesai", new Object[][]{{1, 2, 1}});   // klien mengirim harga Rp 1
        penjualanDao.simpan(hargaCurang);
        cek("U-65", "SEC Harga dari klien diabaikan, DAO memakai harga master (2 x 10.000 = 20.000)",
                penjualanDao.totalDari(hargaCurang.getIdPenjualan()).compareTo(new BigDecimal("20000")) == 0
                        && hargaCurang.getJumlahBayar().compareTo(new BigDecimal("1000000")) == 0);
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(
                "DELETE FROM penjualan WHERE no_transaksi = ?")) {
            ps.setString(1, hargaCurang.getNoTransaksi());
            ps.executeUpdate();
        }

        // --- keamanan akun
        masuk("admin");
        Pengguna dirinya = penggunaDao.cariByUsername("admin");
        Pengguna nonaktifDiri = penggunaDao.cariByUsername("admin");
        nonaktifDiri.setAktif(false);
        nonaktifDiri.setPasswordBaru("");
        cek("U-66", "SEC Admin IT tidak dapat menonaktifkan akunnya sendiri", menolakDao(() -> penggunaDao.ubah(nonaktifDiri), "sedang dipakai"));
        cek("U-67", "SEC Admin IT tidak dapat menghapus akunnya sendiri", menolakDao(() -> penggunaDao.hapus(dirinya.getIdPengguna()), "tidak dapat dihapus"));
        Pengguna perankeliru = new Pengguna();
        perankeliru.setNamaLengkap("Peran Keliru");
        perankeliru.setUsername("peran_keliru");
        perankeliru.setPasswordBaru("abcdef");
        perankeliru.setPeran("superuser");
        cek("U-68", "SEC Peran yang tidak dikenal ditolak", menolakDao(() -> penggunaDao.tambah(perankeliru), "Peran tidak dikenal"));
        Pengguna uOwner = new Pengguna();
        uOwner.setNamaLengkap("Owner Uji");
        uOwner.setUsername("owner_uji");
        uOwner.setPasswordBaru("abcdef");
        uOwner.setPeran("owner");
        penggunaDao.tambah(uOwner);
        cek("U-69", "ROLE Admin IT dapat membuat akun Owner", penggunaDao.cari("owner_uji", "owner").size() == 1);
        penggunaDao.hapus(penggunaDao.cariByUsername("owner_uji").getIdPengguna());

        // --- pembelian bahan
        masuk("petugas");
        PembelianDao pembelianDao = new PembelianDao();
        BigDecimal singkongAwal = bahanDao.cari("Singkong", null).get(0).getStokSaatIni();
        pembelianDao.simpan(new PembelianBahan(0, LocalDate.of(2026, 11, 10), 4, null, null, 3, null,
                new BigDecimal("5"), new BigDecimal("4500"), null, "uji otomatis"));
        cek("U-70", "BELI Pembelian bahan menambah stok bahan (Singkong +5)",
                bahanDao.cari("Singkong", null).get(0).getStokSaatIni().compareTo(singkongAwal.add(new BigDecimal("5"))) == 0);
        PembelianBahan barisBeli = pembelianDao.cari("Singkong", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10)).get(0);
        cek("U-71", "BELI Pembelian tercatat atas nama petugas yang masuk", barisBeli != null && "Rina Marlina".equals(barisBeli.namaPetugas()));
        pembelianDao.hapus(barisBeli.id());
        cek("U-72", "BELI Pembatalan pembelian mengembalikan stok",
                bahanDao.cari("Singkong", null).get(0).getStokSaatIni().compareTo(singkongAwal) == 0);
        PembelianBahan beliBerasUji = pembelianDao.cari("Beras", LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 16)).get(0);
        cek("U-73", "BELI Pembelian yang bahannya sudah terpakai produksi tidak dapat dibatalkan",
                menolakDao(() -> pembelianDao.hapus(beliBerasUji.id()), "sudah dipakai"));
        cek("U-74", "BELI Jumlah pembelian nol ditolak", menolakDao(() -> pembelianDao.simpan(new PembelianBahan(0, LocalDate.of(2026, 11, 10),
                4, null, null, 3, null, BigDecimal.ZERO, new BigDecimal("1"), null, null)), "lebih dari 0"));
        masuk("owner");
        cek("U-75", "BELI Owner dapat melihat pembelian tetapi tidak dapat mencatat",
                !pembelianDao.cari("", null, null).isEmpty()
                        && menolakDao(() -> pembelianDao.simpan(new PembelianBahan(0, LocalDate.of(2026, 11, 10), 4, null, null, 3, null,
                        new BigDecimal("1"), new BigDecimal("1"), null, null)), "tidak memiliki hak"));

        // --- produksi
        masuk("petugas");
        ProduksiDao produksiDao = new ProduksiDao();
        BigDecimal tapeSebelumProd = stokProduk(produkDao, 1);
        BigDecimal berasSebelum = bahanDao.cari("Beras Ketan", null).get(0).getStokSaatIni();
        cek("U-76", "PROD Harga rata-rata beras = (30 x 15.000 + 10 x 15.500) / 40 = 15.125",
                produksiDao.hargaRataRata(1).compareTo(new BigDecimal("15125.00")) == 0);
        long produksiAwal = hitung("produksi");
        long pbAwal = hitung("produksi_bahan");
        String kode = produksiDao.simpan(LocalDate.of(2026, 11, 10), 1, new BigDecimal("10"), "uji otomatis",
                List.of(new ProduksiBahan(1, null, null, new BigDecimal("2"), null), new ProduksiBahan(2, null, null, new BigDecimal("10"), null)),
                List.of(new BiayaProduksi("Gas", new BigDecimal("5000"), null)));
        cek("U-77", "PROD Kode produksi berurutan (PRD-004)", "PRD-004".equals(kode));
        cek("U-78", "PROD Stok produk +10 dan stok beras -2 sekaligus",
                stokProduk(produkDao, 1).compareTo(tapeSebelumProd.add(new BigDecimal("10"))) == 0
                        && bahanDao.cari("Beras Ketan", null).get(0).getStokSaatIni().compareTo(berasSebelum.subtract(new BigDecimal("2"))) == 0);
        Produksi baruProd = produksiDao.cari("PRD-004", null, null).get(0);
        cek("U-79", "PROD Biaya dihitung: bahan 2 x 15.125 + 10 x 200 = 32.250; total 37.250; per unit 3.725",
                baruProd.biayaBahan().compareTo(new BigDecimal("32250")) == 0 && baruProd.totalBiaya().compareTo(new BigDecimal("37250")) == 0
                        && baruProd.biayaPerUnit().compareTo(new BigDecimal("3725.00")) == 0);
        cek("U-80", "PROD Rincian bahan dan biaya tersimpan",
                produksiDao.bahanDari(baruProd.id()).size() == 2 && produksiDao.biayaDari(baruProd.id()).size() == 1);
        long produksiSesudahOk = hitung("produksi");
        cek("U-81", "PROD Stok bahan tidak cukup ditolak",
                menolakDao(() -> produksiDao.simpan(LocalDate.of(2026, 11, 10), 1, new BigDecimal("1"), null,
                        List.of(new ProduksiBahan(2, null, null, new BigDecimal("100000"), null)), List.of()), "tidak mencukupi"));
        cek("U-82", "PROD Kegagalan tidak meninggalkan data (rollback)",
                hitung("produksi") == produksiSesudahOk && hitung("produksi_bahan") == pbAwal + 2);
        cek("U-83", "PROD Produksi tanpa bahan ditolak",
                menolakDao(() -> produksiDao.simpan(LocalDate.of(2026, 11, 10), 1, new BigDecimal("1"), null, List.of(), List.of()), "minimal satu bahan"));
        Produksi prd001 = produksiDao.cari("PRD-001", null, null).get(0);
        cek("U-84", "PROD Produksi yang hasilnya sudah terjual tidak dapat dibatalkan",
                menolakDao(() -> produksiDao.hapus(prd001.id()), "tidak dapat dibatalkan"));
        produksiDao.hapus(baruProd.id());
        cek("U-85", "PROD Pembatalan produksi baru mengembalikan stok produk dan bahan",
                stokProduk(produkDao, 1).compareTo(tapeSebelumProd) == 0
                        && bahanDao.cari("Beras Ketan", null).get(0).getStokSaatIni().compareTo(berasSebelum) == 0 && hitung("produksi") == produksiAwal);

        // --- produk rusak
        RusakDao rusakDao = new RusakDao();
        BigDecimal tapeSblmRusak = stokProduk(produkDao, 1);
        rusakDao.simpan(LocalDate.of(2026, 11, 10), 1, null, new BigDecimal("1"), "uji otomatis");
        cek("U-86", "RUSAK Produk rusak mengurangi stok produk (Tape -1)",
                stokProduk(produkDao, 1).compareTo(tapeSblmRusak.subtract(BigDecimal.ONE)) == 0);
        ProdukRusak barisRusak = rusakDao.cari("uji otomatis", null, null).get(0);
        rusakDao.hapus(barisRusak.id());
        cek("U-87", "RUSAK Menghapus catatan mengembalikan stok", stokProduk(produkDao, 1).compareTo(tapeSblmRusak) == 0);
        cek("U-88", "RUSAK Jumlah rusak melebihi stok ditolak",
                menolakDao(() -> rusakDao.simpan(LocalDate.of(2026, 11, 10), 1, null, new BigDecimal("99999"), null), "tidak mencukupi"));
        cek("U-89", "RUSAK Batch produksi harus milik produk yang sama",
                menolakDao(() -> rusakDao.simpan(LocalDate.of(2026, 11, 10), 1, prd001.id() + 1, BigDecimal.ONE, null), "bukan batch"));

        // --- laporan Owner
        masuk("owner");
        LaporanDao laporanDao = new LaporanDao();
        LaporanDao.Tabel lp = laporanDao.penjualan(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        cek("U-90", "LAP Laporan penjualan: 4 transaksi data uji, pendapatan selesai Rp 236.000",
                lp.baris().size() == 4 && lp.ringkasan().contains("Rp 236.000"));
        LaporanDao.Tabel pp = laporanDao.penjualanPerProduk(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        cek("U-91", "LAP Penjualan per produk menjumlah ke Rp 236.000", pp.ringkasan().contains("Rp 236.000"));
        LaporanDao.Tabel lb = laporanDao.pembelian(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        cek("U-92", "LAP Laporan pembelian: 5 pembelian, total Rp 770.000",
                lb.baris().size() == 5 && lb.ringkasan().contains("Rp 770.000"));
        LaporanDao.Tabel lprod = laporanDao.produksi(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        cek("U-93", "LAP Laporan produksi dan biaya memuat 3 batch", lprod.baris().size() == 3);
        cek("U-94", "LAP Laporan persediaan memuat bahan baku dan produk jadi", laporanDao.persediaan().baris().size() >= 8);
        cek("U-95", "LAP Rentang tanggal terbalik ditolak",
                menolakDao(() -> laporanDao.penjualan(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1)), "tidak boleh sebelum"));
        cek("U-96", "ROLE Owner dapat memantau aktivitas operasional (log)", !new LogDao().operasionalTerbaru(5).isEmpty());

        // --- audit, konfigurasi
        LogDao.catat(null, "penyusup", "LOGIN_GAGAL", "uji otomatis");
        masuk("admin");
        LogDao logDao = new LogDao();
        cek("U-97", "AUDIT Login gagal tercatat dan terlihat oleh Admin IT",
                logDao.cari("penyusup", "LOGIN_GAGAL", null, null, 10).size() >= 1 && new PenggunaDao().ringkasan().loginGagal24Jam() >= 1);
        cek("U-98", "AUDIT Perubahan penting tercatat (penjualan, pembelian, produksi)",
                !logDao.cari("", "PENJUALAN_BARU", null, null, 5).isEmpty() && !logDao.cari("", "PRODUKSI", null, null, 5).isEmpty()
                        && !logDao.cari("", "PEMBELIAN", null, null, 5).isEmpty());
        KonfigurasiDao konfig = new KonfigurasiDao();
        String namaLama = konfig.ambil(KonfigurasiDao.NAMA_USAHA, "");
        konfig.simpan(Map.of(KonfigurasiDao.NAMA_USAHA, "Nama Uji"));
        cek("U-99", "KONFIG Admin IT dapat mengubah konfigurasi", "Nama Uji".equals(konfig.ambil(KonfigurasiDao.NAMA_USAHA, "")));
        konfig.simpan(Map.of(KonfigurasiDao.NAMA_USAHA, namaLama));
        cek("U-100", "KONFIG Konfigurasi dikembalikan", namaLama.equals(konfig.ambil(KonfigurasiDao.NAMA_USAHA, "")));
        masuk("petugas");
        cek("U-101", "KONFIG Petugas tetap dapat membaca nama usaha", !konfig.ambil(KonfigurasiDao.NAMA_USAHA, "").isEmpty());
        Session.keluar();
        cek("U-102", "SEC Tanpa sesi login, proses data ditolak", menolakDao(() -> penjualanDao.cari("", null), "Sesi tidak ditemukan"));

        // bersihkan log uji
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(
                "DELETE FROM log_aktivitas WHERE username = 'penyusup'")) {
            ps.executeUpdate();
        }

        System.out.println("-------------------------------------------");
        System.out.printf("RINGKASAN: %d skenario LULUS, %d skenario GAGAL%n", lulus, gagal);
        System.exit(gagal == 0 ? 0 : 1);
    }
}
