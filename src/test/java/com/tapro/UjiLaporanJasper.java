package com.tapro;

import com.tapro.dao.LaporanDao;
import com.tapro.dao.PenggunaDao;
import com.tapro.dao.PenjualanDao;
import com.tapro.model.DataLaporan;
import com.tapro.model.Penjualan;
import com.tapro.report.LaporanJasper;
import com.tapro.util.Session;
import java.io.File;
import java.time.LocalDate;

/** Uji laporan JasperReports: mengisi tiga laporan dan struk dengan data nyata, mengekspor PDF, memeriksa hasilnya. */
public class UjiLaporanJasper {

    private static int lulus;
    private static int gagal;

    private static void cek(String kode, String teks, boolean ok) {
        System.out.printf("[%s] %s  %s%n", ok ? "LULUS" : "GAGAL", kode, teks);
        if (ok) {
            lulus++;
        } else {
            gagal++;
        }
    }

    private static boolean pdfValid(File f) throws Exception {
        if (!f.exists() || f.length() < 1500) {
            return false;
        }
        byte[] kepala = new byte[5];
        try (var in = new java.io.FileInputStream(f)) {
            in.read(kepala);
        }
        return new String(kepala).startsWith("%PDF");
    }

    private interface Sumber {
        DataLaporan ambil();
    }

    /** True bila pemanggilan ditolak karena peran tidak berhak. */
    private static boolean ditolak(Sumber s) {
        try {
            s.ambil();
            return false;
        } catch (com.tapro.dao.DaoException e) {
            return e.getMessage().contains("tidak memiliki hak");
        }
    }

    private static boolean pdf(DataLaporan d, File f) throws Exception {
        LaporanJasper.eksporPdf(d, f);
        return pdfValid(f);
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        File folder = new File(args.length > 0 ? args[0] : "pdf");
        folder.mkdirs();
        PenggunaDao pd = new PenggunaDao();
        LocalDate d1 = LocalDate.of(2026, 11, 1);
        LocalDate d2 = LocalDate.of(2026, 11, 30);

        // ---------------- OWNER: kedelapan laporan ----------------
        Session.masuk(pd.cariByUsername("owner"));
        LaporanDao dao = new LaporanDao();
        DataLaporan l1 = dao.masterProduk();
        cek("J-01", "L1 Data Master Produk: PDF terbentuk (Owner)", pdf(l1, new File(folder, "1-master-produk.pdf")) && l1.baris().size() >= 4);
        DataLaporan l2 = dao.penjualanPeriode(d1, d2);
        cek("J-02", "L2 Penjualan Periode: PDF terbentuk, Owner melihat 4 transaksi", pdf(l2, new File(folder, "2-penjualan-periode.pdf")) && l2.baris().size() == 4);
        cek("J-03", "L2 Parameter periode memengaruhi isi (periode kosong = 0 baris)",
                dao.penjualanPeriode(LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 31)).baris().isEmpty());
        DataLaporan l3 = dao.rekapPenjualanProduk(d1, d2);
        cek("J-04", "L3 Rekap Penjualan per Produk bergrafik: PDF terbentuk", pdf(l3, new File(folder, "3-rekap-penjualan.pdf")) && l3.baris().size() == 3);
        DataLaporan l4 = dao.stokBahan();
        cek("J-05", "L4 Stok Bahan Baku: PDF terbentuk (Owner)", pdf(l4, new File(folder, "4-stok-bahan.pdf")) && l4.baris().size() >= 4);
        DataLaporan l5 = dao.pembelianPeriode(d1, d2);
        cek("J-06", "L5 Pembelian Bahan Periode: PDF terbentuk, 5 pembelian, total Rp 770.000",
                pdf(l5, new File(folder, "5-pembelian-periode.pdf")) && l5.baris().size() == 5 && "Rp 770.000".equals(l5.parameter().get("TOTAL_PEMBELIAN")));
        DataLaporan l6 = dao.produksiBiaya(d1, d2);
        cek("J-07", "L6 Produksi dan Biaya: PDF terbentuk, 3 batch", pdf(l6, new File(folder, "6-produksi-biaya.pdf")) && l6.baris().size() == 3);
        DataLaporan l7 = dao.kinerjaUsaha(d1, d2);
        cek("J-08", "L7 Kinerja Usaha bergrafik: PDF terbentuk, pendapatan Rp 236.000",
                pdf(l7, new File(folder, "7-kinerja-usaha.pdf")) && l7.baris().size() == 3 && "Rp 236.000".equals(l7.baris().get(0).get("nilaiTeks")));
        DataLaporan l8 = dao.penjualanHarian(LocalDate.of(2026, 11, 19));
        java.util.Map<String, ?> tape = l8.baris().stream().filter(b -> "Tape Ketan".equals(b.get("produk"))).findFirst().orElse(null);
        cek("J-17", "L8 Penjualan Harian 19-11-2026: PDF terbentuk; Tape Ketan stok awal 40, terjual 10, stok akhir 16; total terjual 15, Rp 140.000",
                pdf(l8, new File(folder, "8-penjualan-harian.pdf")) && l8.baris().size() == 4 && tape != null
                        && "40".equals(tape.get("stokAwal")) && "10".equals(tape.get("terjual")) && "16".equals(tape.get("stokAkhir"))
                        && "15".equals(l8.parameter().get("TOTAL_TERJUAL")) && "Rp 140.000".equals(l8.parameter().get("TOTAL_PENDAPATAN")));
        cek("J-09", "Rentang tanggal terbalik ditolak", ditolakPesan(() -> dao.kinerjaUsaha(d2, d1), "tidak boleh sebelum"));

        // transaksi milik pengguna lain (id 1) untuk menguji cakupan laporan 2
        try (java.sql.Connection k = com.tapro.util.DBConnection.getConnection(); java.sql.PreparedStatement ps = k.prepareStatement(
                "INSERT INTO penjualan (no_transaksi, tanggal, nama_pembeli, metode_bayar, status, id_pengguna) "
                        + "VALUES ('TRX-UJI-LAIN', '2026-11-10', 'Lain', 'tunai', 'dipesan', 1)")) {
            ps.executeUpdate();
        }
        cek("J-10", "L2 Owner melihat semua transaksi (5 baris)", dao.penjualanPeriode(d1, d2).baris().size() == 5);

        // ---------------- PETUGAS: L2 (miliknya), L4 ----------------
        Session.masuk(pd.cariByUsername("petugas"));
        LaporanDao dp = new LaporanDao();
        DataLaporan p2 = dp.penjualanPeriode(d1, d2);
        cek("J-11", "L2 Petugas hanya melihat transaksinya sendiri (4 baris, bukan 5)", p2.baris().size() == 4
                && pdf(p2, new File(folder, "2b-penjualan-saya-petugas.pdf")));
        cek("J-12", "L4 Petugas dapat membuka Stok Bahan Baku", pdf(dp.stokBahan(), new File(folder, "4b-stok-bahan-petugas.pdf")));
        cek("J-13", "Petugas ditolak: L1, L3, L5, L6, L7, L8",
                ditolak(dp::masterProduk) && ditolak(() -> dp.penjualanHarian(d1)) && ditolak(() -> dp.rekapPenjualanProduk(d1, d2)) && ditolak(() -> dp.pembelianPeriode(d1, d2))
                        && ditolak(() -> dp.produksiBiaya(d1, d2)) && ditolak(() -> dp.kinerjaUsaha(d1, d2)));
        PenjualanDao pj = new PenjualanDao();
        Penjualan p = pj.cari("", "selesai").get(0);
        DataLaporan struk = pj.dataStruk(p.getIdPenjualan());
        cek("J-14", "Struk transaksi: PDF terbentuk", pdf(struk, new File(folder, "struk.pdf")) && struk.baris().size() >= 1);

        // ---------------- ADMIN IT: L1, L4 ----------------
        Session.masuk(pd.cariByUsername("admin"));
        LaporanDao da = new LaporanDao();
        cek("J-15", "L1 dan L4 dapat dibuka Admin IT (data master)", pdf(da.masterProduk(), new File(folder, "1b-master-admin.pdf"))
                && pdf(da.stokBahan(), new File(folder, "4c-stok-admin.pdf")));
        File xlsx = new File(folder, "1c-master-admin.xlsx");
        LaporanJasper.eksporXlsx(da.masterProduk(), xlsx);
        cek("J-18", "L1 Data Master Produk: Excel (.xlsx) terbentuk dan berisi data", xlsx.isFile() && xlsx.length() > 1000);
        cek("J-16", "Admin IT ditolak: L2, L3, L5, L6, L7 (tidak menyentuh data bisnis)",
                ditolak(() -> da.penjualanPeriode(d1, d2)) && ditolak(() -> da.rekapPenjualanProduk(d1, d2)) && ditolak(() -> da.pembelianPeriode(d1, d2))
                        && ditolak(() -> da.produksiBiaya(d1, d2)) && ditolak(() -> da.kinerjaUsaha(d1, d2)));

        try (java.sql.Connection k = com.tapro.util.DBConnection.getConnection(); java.sql.PreparedStatement ps = k.prepareStatement(
                "DELETE FROM penjualan WHERE no_transaksi = 'TRX-UJI-LAIN'")) {
            ps.executeUpdate();
        }
        System.out.printf("RINGKASAN JASPER: %d LULUS, %d GAGAL%n", lulus, gagal);
        System.exit(gagal == 0 ? 0 : 1);
    }

    private static boolean ditolakPesan(Sumber s, String bagian) {
        try {
            s.ambil();
            return false;
        } catch (com.tapro.dao.DaoException e) {
            return e.getMessage().contains(bagian);
        }
    }
}
