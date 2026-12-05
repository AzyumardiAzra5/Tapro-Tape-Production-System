package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.DataLaporan;
import com.tapro.util.DBConnection;
import com.tapro.util.Session;
import com.tapro.util.Format;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.awt.Image;
import java.io.InputStream;
import javax.imageio.ImageIO;
import java.time.LocalDate;

/** Laporan untuk Owner. Setiap laporan menghasilkan {@link Tabel} (kolom, baris, ringkasan) yang dapat ditampilkan dan diekspor. */
public class LaporanDao {

    /** Hasil laporan. {@code ringkasan} adalah satu baris teks total di atas tabel. */
    public record Tabel(String judul, String[] kolom, List<Object[]> baris, String ringkasan) {
    }

    private static Date tgl(LocalDate d) {
        return Date.valueOf(d);
    }

    private static void periksaRentang(LocalDate dari, LocalDate sampai) {
        periksaRentang(Izin.LAPORAN_LIHAT, dari, sampai);
    }

    private static void periksaRentang(Izin izin, LocalDate dari, LocalDate sampai) {
        Otorisasi.wajib(izin);
        if (dari == null || sampai == null) {
            throw new DaoException("Tanggal awal dan akhir wajib diisi.");
        }
        if (sampai.isBefore(dari)) {
            throw new DaoException("Tanggal akhir tidak boleh sebelum tanggal awal.");
        }
    }

    /** Daftar transaksi penjualan pada rentang tanggal; ringkasan memisahkan selesai, dipesan, dan batal. */
    public Tabel penjualan(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        String sql = "SELECT v.no_transaksi, v.tanggal, COALESCE(v.nama_pembeli, '-'), v.metode_bayar, v.status, v.total_penjualan, u.nama_lengkap "
                + "FROM v_total_penjualan v JOIN penjualan j ON j.id_penjualan = v.id_penjualan "
                + "JOIN pengguna u ON u.id_pengguna = j.id_pengguna "
                + "WHERE v.tanggal BETWEEN ? AND ? ORDER BY v.tanggal, v.no_transaksi";
        List<Object[]> baris = new ArrayList<>();
        BigDecimal selesai = BigDecimal.ZERO;
        BigDecimal dipesan = BigDecimal.ZERO;
        int nSelesai = 0;
        int nBatal = 0;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String status = rs.getString(5);
                    BigDecimal total = rs.getBigDecimal(6);
                    if ("selesai".equals(status)) {
                        selesai = selesai.add(total);
                        nSelesai++;
                    } else if ("dipesan".equals(status)) {
                        dipesan = dipesan.add(total);
                    } else {
                        nBatal++;
                    }
                    baris.add(new Object[]{rs.getString(1), Format.tanggal(rs.getDate(2).toLocalDate()), rs.getString(3),
                            rs.getString(4), status, Format.rupiah(total), rs.getString(7)});
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "membuat laporan penjualan");
        }
        return new Tabel("Laporan Penjualan",
                new String[]{"No. Transaksi", "Tanggal", "Pembeli", "Metode", "Status", "Total", "Dicatat oleh"}, baris,
                "Pendapatan (selesai): " + Format.rupiah(selesai) + " dari " + nSelesai + " transaksi   |   Pesanan menunggu: "
                        + Format.rupiah(dipesan) + "   |   Dibatalkan: " + nBatal);
    }

    /** Penjualan per produk (transaksi selesai) pada rentang tanggal. */
    public Tabel penjualanPerProduk(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        String sql = "SELECT p.nama_produk, p.satuan, SUM(d.jumlah), SUM(d.subtotal) "
                + "FROM penjualan_detail d JOIN penjualan j ON j.id_penjualan = d.id_penjualan "
                + "JOIN produk p ON p.id_produk = d.id_produk "
                + "WHERE j.status = 'selesai' AND j.tanggal BETWEEN ? AND ? GROUP BY p.id_produk, p.nama_produk, p.satuan "
                + "ORDER BY SUM(d.subtotal) DESC";
        List<Object[]> baris = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    total = total.add(rs.getBigDecimal(4));
                    baris.add(new Object[]{rs.getString(1), rs.getString(2), Format.angka(rs.getBigDecimal(3)), Format.rupiah(rs.getBigDecimal(4))});
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "membuat laporan penjualan per produk");
        }
        return new Tabel("Penjualan per Produk", new String[]{"Produk", "Satuan", "Jumlah Terjual", "Nilai Penjualan"}, baris,
                "Total nilai penjualan (selesai): " + Format.rupiah(total));
    }

    /** Pembelian bahan baku pada rentang tanggal. */
    public Tabel pembelian(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        String sql = "SELECT p.tanggal, b.nama_bahan, s.nama_pemasok, p.jumlah, b.satuan, p.harga_satuan, p.jumlah * p.harga_satuan "
                + "FROM pembelian_bahan p JOIN bahan_baku b ON b.id_bahan = p.id_bahan JOIN pemasok s ON s.id_pemasok = p.id_pemasok "
                + "WHERE p.tanggal BETWEEN ? AND ? ORDER BY p.tanggal, p.id_pembelian";
        List<Object[]> baris = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    total = total.add(rs.getBigDecimal(7));
                    baris.add(new Object[]{Format.tanggal(rs.getDate(1).toLocalDate()), rs.getString(2), rs.getString(3),
                            Format.angka(rs.getBigDecimal(4)) + " " + rs.getString(5), Format.rupiah(rs.getBigDecimal(6)),
                            Format.rupiah(rs.getBigDecimal(7))});
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "membuat laporan pembelian");
        }
        return new Tabel("Laporan Pembelian Bahan", new String[]{"Tanggal", "Bahan", "Pemasok", "Jumlah", "Harga Satuan", "Total"}, baris,
                "Total pembelian: " + Format.rupiah(total) + " dalam " + baris.size() + " pembelian");
    }

    /** Produksi dan biaya per batch (dari view v_biaya_produksi). */
    public Tabel produksi(LocalDate dari, LocalDate sampai) {
        periksaRentang(dari, sampai);
        String sql = "SELECT v.kode_produksi, v.tanggal, pr.nama_produk, v.jumlah_hasil, pr.satuan, v.biaya_bahan, v.biaya_lain, v.total_biaya "
                + "FROM v_biaya_produksi v JOIN produk pr ON pr.id_produk = v.id_produk "
                + "WHERE v.tanggal BETWEEN ? AND ? ORDER BY v.tanggal, v.kode_produksi";
        List<Object[]> baris = new ArrayList<>();
        BigDecimal biaya = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal hasil = rs.getBigDecimal(4);
                    BigDecimal total = rs.getBigDecimal(8);
                    BigDecimal perUnit = hasil.signum() == 0 ? BigDecimal.ZERO
                            : total.divide(hasil, 0, java.math.RoundingMode.HALF_UP);
                    biaya = biaya.add(total);
                    baris.add(new Object[]{rs.getString(1), Format.tanggal(rs.getDate(2).toLocalDate()), rs.getString(3),
                            Format.angka(hasil) + " " + rs.getString(5), Format.rupiah(rs.getBigDecimal(6)),
                            Format.rupiah(rs.getBigDecimal(7)), Format.rupiah(total), Format.rupiah(perUnit)});
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "membuat laporan produksi");
        }
        return new Tabel("Laporan Produksi dan Biaya",
                new String[]{"Kode", "Tanggal", "Produk", "Hasil", "Biaya Bahan", "Biaya Lain", "Total Biaya", "Biaya / Unit"}, baris,
                "Total biaya produksi: " + Format.rupiah(biaya) + " dalam " + baris.size() + " batch");
    }

    /** Posisi persediaan saat ini: bahan baku dan produk jadi, tanpa rentang tanggal. */
    public Tabel persediaan() {
        Otorisasi.wajib(Izin.LAPORAN_LIHAT);
        List<Object[]> baris = new ArrayList<>();
        int menipis = 0;
        try (Connection k = DBConnection.getConnection()) {
            try (PreparedStatement ps = k.prepareStatement(
                    "SELECT nama_bahan, satuan, stok_saat_ini, stok_minimum FROM v_stok_bahan ORDER BY nama_bahan");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean tipis = rs.getBigDecimal(3).compareTo(rs.getBigDecimal(4)) <= 0;
                    menipis += tipis ? 1 : 0;
                    baris.add(new Object[]{"Bahan baku", rs.getString(1), rs.getString(2), Format.angka(rs.getBigDecimal(3)),
                            Format.angka(rs.getBigDecimal(4)), tipis ? "menipis" : "aman"});
                }
            }
            try (PreparedStatement ps = k.prepareStatement(
                    "SELECT s.nama_produk, s.satuan, s.stok_saat_ini FROM v_stok_produk s JOIN produk p ON p.id_produk = s.id_produk "
                            + "WHERE p.aktif = 1 ORDER BY s.nama_produk");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean habis = rs.getBigDecimal(3).signum() <= 0;
                    baris.add(new Object[]{"Produk jadi", rs.getString(1), rs.getString(2), Format.angka(rs.getBigDecimal(3)), "-",
                            habis ? "habis" : "tersedia"});
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "membuat laporan persediaan");
        }
        return new Tabel("Laporan Persediaan", new String[]{"Jenis", "Nama", "Satuan", "Stok Saat Ini", "Stok Minimum", "Status"}, baris,
                menipis + " bahan baku berada pada atau di bawah stok minimum");
    }

    // ------------------------------------------------------------------ data untuk JasperReports
    /** Parameter umum semua laporan: identitas usaha (dari konfigurasi) dan pencetak. */
    public static Map<String, Object> parameterUmum() {
        Map<String, String> c = new KonfigurasiDao().semua();
        Map<String, Object> p = new HashMap<>();
        p.put("NAMA_USAHA", c.getOrDefault(KonfigurasiDao.NAMA_USAHA, "TAPRO"));
        p.put("ALAMAT_USAHA", c.getOrDefault(KonfigurasiDao.ALAMAT_USAHA, ""));
        p.put("TELEPON_USAHA", c.getOrDefault(KonfigurasiDao.TELEPON_USAHA, ""));
        p.put("DICETAK_OLEH", Session.getPengguna() == null ? "-" : Session.getPengguna().getNamaLengkap());
        p.put("TANGGAL_CETAK", Format.tanggal(LocalDate.now()));
        p.put("LOGO", muatLogo());
        return p;
    }

    /** Logo untuk kop struk; null bila berkas tidak ada (struk tetap dicetak tanpa logo). */
    private static Image muatLogo() {
        try (InputStream in = LaporanDao.class.getResourceAsStream("/img/logo-ikon.png")) {
            return in == null ? null : ImageIO.read(in);
        } catch (java.io.IOException e) {
            return null;
        }
    }

    /** Laporan data master: daftar produk, harga, dan stok saat ini. */
    public DataLaporan masterProduk() {
        Otorisasi.wajib(Izin.LAPORAN_MASTER_PRODUK);
        String sql = "SELECT p.nama_produk, p.satuan, p.harga_jual, s.stok_saat_ini, p.aktif "
                + "FROM produk p JOIN v_stok_produk s ON s.id_produk = p.id_produk ORDER BY p.nama_produk";
        List<Map<String, ?>> baris = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> b = new HashMap<>();
                b.put("produk", rs.getString(1));
                b.put("satuan", rs.getString(2));
                b.put("harga", Format.rupiah(rs.getBigDecimal(3)));
                b.put("stok", Format.angka(rs.getBigDecimal(4)));
                b.put("status", rs.getBoolean(5) ? "Aktif" : "Nonaktif");
                baris.add(b);
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan laporan data master");
        }
        Map<String, Object> param = parameterUmum();
        param.put("JUMLAH_DATA", baris.size());
        return new DataLaporan("master_produk", "Laporan Data Master Produk", param, baris);
    }

    /** Laporan transaksi penjualan ber-parameter periode (semua status; total hanya transaksi selesai). */
    public DataLaporan penjualanPeriode(LocalDate dari, LocalDate sampai) {
        periksaRentang(Izin.LAPORAN_PENJUALAN, dari, sampai);
        boolean saya = Session.getPengguna().isPetugas();      // petugas hanya melihat transaksinya sendiri
        String sql = "SELECT v.no_transaksi, v.tanggal, COALESCE(v.nama_pembeli, '-'), v.metode_bayar, v.status, v.total_penjualan, u.nama_lengkap "
                + "FROM v_total_penjualan v JOIN penjualan j ON j.id_penjualan = v.id_penjualan "
                + "JOIN pengguna u ON u.id_pengguna = j.id_pengguna WHERE v.tanggal BETWEEN ? AND ? AND (? = 0 OR j.id_pengguna = ?) ORDER BY v.tanggal, v.no_transaksi";
        List<Map<String, ?>> baris = new ArrayList<>();
        BigDecimal selesai = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            int idSaya = saya ? Session.getPengguna().getIdPengguna() : 0;
            ps.setInt(3, idSaya);
            ps.setInt(4, idSaya);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> b = new HashMap<>();
                    b.put("noTransaksi", rs.getString(1));
                    b.put("tanggal", Format.tanggal(rs.getDate(2).toLocalDate()));
                    b.put("pembeli", rs.getString(3));
                    b.put("metode", rs.getString(4));
                    b.put("status", rs.getString(5));
                    b.put("total", Format.rupiah(rs.getBigDecimal(6)));
                    b.put("petugas", rs.getString(7));
                    if ("selesai".equals(rs.getString(5))) {
                        selesai = selesai.add(rs.getBigDecimal(6));
                    }
                    baris.add(b);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan laporan penjualan");
        }
        Map<String, Object> param = parameterUmum();
        param.put("PERIODE", Format.tanggal(dari) + " s.d. " + Format.tanggal(sampai) + (saya ? "  (transaksi saya)" : ""));
        param.put("TOTAL_SELESAI", Format.rupiah(selesai));
        param.put("JUMLAH_TRANSAKSI", baris.size());
        return new DataLaporan("penjualan_periode", "Laporan Penjualan Periode", param, baris);
    }

    /**
     * Laporan penjualan harian per produk: harga, stok awal, terjual, stok akhir, dan pendapatan pada satu tanggal.
     * Stok awal = posisi stok sebelum tanggal itu; stok akhir = posisi stok pada akhir tanggal itu (produksi, penjualan
     * non-batal, dan produk rusak). Terjual dan pendapatan hanya menghitung transaksi berstatus selesai.
     */
    public DataLaporan penjualanHarian(LocalDate hari) {
        Otorisasi.wajib(Izin.LAPORAN_PENJUALAN_HARIAN);
        if (hari == null) {
            throw new DaoException("Tanggal laporan wajib diisi.");
        }
        String stok = "COALESCE((SELECT SUM(x.jumlah_hasil) FROM produksi x WHERE x.id_produk = p.id_produk AND x.tanggal %1$s ?), 0) "
                + "- COALESCE((SELECT SUM(d.jumlah) FROM penjualan_detail d JOIN penjualan j ON j.id_penjualan = d.id_penjualan "
                + "WHERE d.id_produk = p.id_produk AND j.status <> 'batal' AND j.tanggal %1$s ?), 0) "
                + "- COALESCE((SELECT SUM(r.jumlah) FROM produk_rusak r WHERE r.id_produk = p.id_produk AND r.tanggal %1$s ?), 0)";
        String laku = "(SELECT %1$s FROM penjualan_detail d JOIN penjualan j ON j.id_penjualan = d.id_penjualan "
                + "WHERE d.id_produk = p.id_produk AND j.status = 'selesai' AND j.tanggal = ?)";
        String sql = "SELECT p.nama_produk, p.harga_jual, p.aktif, "
                + String.format(stok, "<") + " AS stok_awal, "
                + "COALESCE(" + String.format(laku, "SUM(d.jumlah)") + ", 0) AS terjual, "
                + String.format(stok, "<=") + " AS stok_akhir, "
                + "COALESCE(" + String.format(laku, "SUM(d.jumlah * d.harga_satuan)") + ", 0) AS pendapatan "
                + "FROM produk p ORDER BY p.nama_produk";
        List<Map<String, ?>> baris = new ArrayList<>();
        BigDecimal totalTerjual = BigDecimal.ZERO;
        BigDecimal totalPendapatan = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            int i = 1;
            for (int n = 0; n < 3; n++) {          // stok awal: produksi, penjualan, rusak sebelum tanggal
                ps.setDate(i++, tgl(hari));
            }
            ps.setDate(i++, tgl(hari));            // terjual
            for (int n = 0; n < 3; n++) {          // stok akhir: sampai dengan tanggal
                ps.setDate(i++, tgl(hari));
            }
            ps.setDate(i, tgl(hari));              // pendapatan
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal terjual = rs.getBigDecimal(5);
                    BigDecimal akhir = rs.getBigDecimal(6);
                    // produk nonaktif hanya ditampilkan bila masih punya stok atau terjual pada hari itu
                    if (!rs.getBoolean(3) && terjual.signum() == 0 && akhir.signum() == 0) {
                        continue;
                    }
                    Map<String, Object> b = new HashMap<>();
                    b.put("produk", rs.getString(1));
                    b.put("harga", Format.rupiah(rs.getBigDecimal(2)));
                    b.put("stokAwal", Format.angka(rs.getBigDecimal(4)));
                    b.put("terjual", Format.angka(terjual));
                    b.put("stokAkhir", Format.angka(akhir));
                    b.put("pendapatan", Format.rupiah(rs.getBigDecimal(7)));
                    totalTerjual = totalTerjual.add(terjual);
                    totalPendapatan = totalPendapatan.add(rs.getBigDecimal(7));
                    baris.add(b);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan laporan penjualan harian");
        }
        Map<String, Object> param = parameterUmum();
        param.put("TANGGAL", Format.tanggal(hari));
        param.put("TOTAL_TERJUAL", Format.angka(totalTerjual));
        param.put("TOTAL_PENDAPATAN", Format.rupiah(totalPendapatan));
        return new DataLaporan("penjualan_harian", "Laporan Penjualan Harian", param, baris);
    }

    /** Rekapitulasi penjualan per produk (transaksi selesai) untuk laporan bergrafik. */
    public DataLaporan rekapPenjualanProduk(LocalDate dari, LocalDate sampai) {
        periksaRentang(Izin.LAPORAN_REKAP_PENJUALAN, dari, sampai);
        String sql = "SELECT p.nama_produk, p.satuan, SUM(d.jumlah), SUM(d.subtotal) "
                + "FROM penjualan_detail d JOIN penjualan j ON j.id_penjualan = d.id_penjualan JOIN produk p ON p.id_produk = d.id_produk "
                + "WHERE j.status = 'selesai' AND j.tanggal BETWEEN ? AND ? GROUP BY p.id_produk, p.nama_produk, p.satuan "
                + "ORDER BY SUM(d.subtotal) DESC";
        List<Map<String, ?>> baris = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> b = new HashMap<>();
                    b.put("produk", rs.getString(1));
                    b.put("satuan", rs.getString(2));
                    b.put("jumlah", rs.getBigDecimal(3));
                    b.put("jumlahTeks", Format.angka(rs.getBigDecimal(3)) + " " + rs.getString(2));
                    b.put("nilai", rs.getBigDecimal(4));
                    b.put("nilaiTeks", Format.rupiah(rs.getBigDecimal(4)));
                    total = total.add(rs.getBigDecimal(4));
                    baris.add(b);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan rekap penjualan");
        }
        Map<String, Object> param = parameterUmum();
        param.put("PERIODE", Format.tanggal(dari) + " s.d. " + Format.tanggal(sampai));
        param.put("TOTAL_NILAI", Format.rupiah(total));
        return new DataLaporan("rekap_penjualan", "Rekapitulasi Penjualan per Produk", param, baris);
    }

    /** Laporan 4 (data master): stok bahan baku saat ini; bahan menipis ditandai. */
    public DataLaporan stokBahan() {
        Otorisasi.wajib(Izin.LAPORAN_STOK_BAHAN);
        List<Map<String, ?>> baris = new ArrayList<>();
        int menipis = 0;
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement(
                     "SELECT nama_bahan, satuan, stok_saat_ini, stok_minimum FROM v_stok_bahan ORDER BY nama_bahan");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                boolean tipis = rs.getBigDecimal(3).compareTo(rs.getBigDecimal(4)) <= 0;
                menipis += tipis ? 1 : 0;
                Map<String, Object> b = new HashMap<>();
                b.put("bahan", rs.getString(1));
                b.put("satuan", rs.getString(2));
                b.put("stok", Format.angka(rs.getBigDecimal(3)));
                b.put("minimum", Format.angka(rs.getBigDecimal(4)));
                b.put("status", tipis ? "MENIPIS" : "Aman");
                baris.add(b);
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan laporan stok bahan");
        }
        Map<String, Object> param = parameterUmum();
        param.put("JUMLAH_DATA", baris.size());
        param.put("JUMLAH_MENIPIS", menipis);
        return new DataLaporan("stok_bahan", "Laporan Stok Bahan Baku", param, baris);
    }

    /** Laporan 5 (transaksi ber-parameter): pembelian bahan baku pada periode. */
    public DataLaporan pembelianPeriode(LocalDate dari, LocalDate sampai) {
        periksaRentang(Izin.LAPORAN_PEMBELIAN, dari, sampai);
        String sql = "SELECT p.tanggal, b.nama_bahan, s.nama_pemasok, p.jumlah, b.satuan, p.harga_satuan, p.jumlah * p.harga_satuan "
                + "FROM pembelian_bahan p JOIN bahan_baku b ON b.id_bahan = p.id_bahan JOIN pemasok s ON s.id_pemasok = p.id_pemasok "
                + "WHERE p.tanggal BETWEEN ? AND ? ORDER BY p.tanggal, p.id_pembelian";
        List<Map<String, ?>> baris = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> b = new HashMap<>();
                    b.put("tanggal", Format.tanggal(rs.getDate(1).toLocalDate()));
                    b.put("bahan", rs.getString(2));
                    b.put("pemasok", rs.getString(3));
                    b.put("jumlah", Format.angka(rs.getBigDecimal(4)) + " " + rs.getString(5));
                    b.put("harga", Format.rupiah(rs.getBigDecimal(6)));
                    b.put("total", Format.rupiah(rs.getBigDecimal(7)));
                    total = total.add(rs.getBigDecimal(7));
                    baris.add(b);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan laporan pembelian");
        }
        Map<String, Object> param = parameterUmum();
        param.put("PERIODE", Format.tanggal(dari) + " s.d. " + Format.tanggal(sampai));
        param.put("TOTAL_PEMBELIAN", Format.rupiah(total));
        param.put("JUMLAH_PEMBELIAN", baris.size());
        return new DataLaporan("pembelian_periode", "Laporan Pembelian Bahan Baku", param, baris);
    }

    /** Laporan 6 (transaksi ber-parameter): produksi per batch beserta biayanya. */
    public DataLaporan produksiBiaya(LocalDate dari, LocalDate sampai) {
        periksaRentang(Izin.LAPORAN_PRODUKSI, dari, sampai);
        String sql = "SELECT v.kode_produksi, v.tanggal, pr.nama_produk, v.jumlah_hasil, pr.satuan, v.biaya_bahan, v.biaya_lain, v.total_biaya "
                + "FROM v_biaya_produksi v JOIN produk pr ON pr.id_produk = v.id_produk "
                + "WHERE v.tanggal BETWEEN ? AND ? ORDER BY v.tanggal, v.kode_produksi";
        List<Map<String, ?>> baris = new ArrayList<>();
        BigDecimal biaya = BigDecimal.ZERO;
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, tgl(dari));
            ps.setDate(2, tgl(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal hasil = rs.getBigDecimal(4);
                    BigDecimal total = rs.getBigDecimal(8);
                    Map<String, Object> b = new HashMap<>();
                    b.put("kode", rs.getString(1));
                    b.put("tanggal", Format.tanggal(rs.getDate(2).toLocalDate()));
                    b.put("produk", rs.getString(3));
                    b.put("hasil", Format.angka(hasil) + " " + rs.getString(5));
                    b.put("biayaBahan", Format.rupiah(rs.getBigDecimal(6)));
                    b.put("biayaLain", Format.rupiah(rs.getBigDecimal(7)));
                    b.put("totalBiaya", Format.rupiah(total));
                    b.put("perUnit", Format.rupiah(hasil.signum() == 0 ? BigDecimal.ZERO
                            : total.divide(hasil, 0, java.math.RoundingMode.HALF_UP)));
                    biaya = biaya.add(total);
                    baris.add(b);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan laporan produksi");
        }
        Map<String, Object> param = parameterUmum();
        param.put("PERIODE", Format.tanggal(dari) + " s.d. " + Format.tanggal(sampai));
        param.put("TOTAL_BIAYA", Format.rupiah(biaya));
        param.put("JUMLAH_BATCH", baris.size());
        return new DataLaporan("produksi_biaya", "Laporan Produksi dan Biaya", param, baris);
    }

    /** Laporan 7 (rekap bergrafik): pendapatan penjualan, pembelian bahan, dan biaya produksi pada periode. */
    public DataLaporan kinerjaUsaha(LocalDate dari, LocalDate sampai) {
        periksaRentang(Izin.LAPORAN_KINERJA, dari, sampai);
        String sql = "SELECT "
                + "(SELECT COALESCE(SUM(total_penjualan), 0) FROM v_total_penjualan WHERE status = 'selesai' AND tanggal BETWEEN ? AND ?), "
                + "(SELECT COALESCE(SUM(jumlah * harga_satuan), 0) FROM pembelian_bahan WHERE tanggal BETWEEN ? AND ?), "
                + "(SELECT COALESCE(SUM(total_biaya), 0) FROM v_biaya_produksi WHERE tanggal BETWEEN ? AND ?)";
        BigDecimal[] nilai = new BigDecimal[3];
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            for (int i = 0; i < 3; i++) {
                ps.setDate(i * 2 + 1, tgl(dari));
                ps.setDate(i * 2 + 2, tgl(sampai));
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                for (int i = 0; i < 3; i++) {
                    nilai[i] = rs.getBigDecimal(i + 1);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menyiapkan laporan kinerja usaha");
        }
        String[] nama = {"Penjualan (selesai)", "Pembelian bahan", "Biaya produksi"};
        List<Map<String, ?>> baris = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Map<String, Object> b = new HashMap<>();
            b.put("indikator", nama[i]);
            b.put("nilai", nilai[i]);
            b.put("nilaiTeks", Format.rupiah(nilai[i]));
            baris.add(b);
        }
        Map<String, Object> param = parameterUmum();
        param.put("PERIODE", Format.tanggal(dari) + " s.d. " + Format.tanggal(sampai));
        return new DataLaporan("kinerja_usaha", "Laporan Kinerja Usaha", param, baris);
    }
}
