package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.util.DBConnection;
import com.tapro.util.Session;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Akses data khusus halaman dashboard (hanya membaca; semua SQL tetap berada di package dao). */
public class DashboardDao {

    /** Angka ringkasan pada kartu bagian atas dashboard. */
    public record Ringkasan(int produkAktif, int bahanMenipis, int penjualan30Hari,
                            BigDecimal omzet30Hari, int pesananMenunggu) {
    }

    /** Angka ringkasan untuk petugas: hanya data operasional, tanpa omzet. */
    public record RingkasanPetugas(int penjualanSaya30Hari, int pesananSayaMenunggu, int produkTersedia, int produkHabis) {
    }

    public record TransaksiTerbaru(String noTransaksi, LocalDate tanggal, String pembeli,
                                   String status, BigDecimal total) {
    }

    public record StokProduk(String nama, String satuan, BigDecimal stok) {
    }

    private static final String SQL_RINGKASAN =
            "SELECT (SELECT COUNT(*) FROM produk WHERE aktif = 1) AS produk_aktif, "
          + "(SELECT COUNT(*) FROM v_stok_bahan WHERE stok_saat_ini <= stok_minimum) AS bahan_menipis, "
          + "(SELECT COUNT(*) FROM penjualan WHERE status <> 'batal' "
          + "    AND tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)) AS penjualan_30_hari, "
          + "(SELECT COALESCE(SUM(total_penjualan), 0) FROM v_total_penjualan WHERE status = 'selesai' "
          + "    AND tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)) AS omzet_30_hari, "
          + "(SELECT COUNT(*) FROM penjualan WHERE status = 'dipesan') AS pesanan_menunggu";

    public Ringkasan ringkasan() {
        Otorisasi.wajib(Izin.DASHBOARD_OWNER);
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement(SQL_RINGKASAN);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new Ringkasan(rs.getInt("produk_aktif"), rs.getInt("bahan_menipis"),
                    rs.getInt("penjualan_30_hari"), rs.getBigDecimal("omzet_30_hari"),
                    rs.getInt("pesanan_menunggu"));
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat ringkasan dashboard");
        }
    }

    private static final String SQL_RINGKASAN_PETUGAS =
            "SELECT (SELECT COUNT(*) FROM penjualan WHERE id_pengguna = ? AND status <> 'batal' "
          + "    AND tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)) AS jual_saya, "
          + "(SELECT COUNT(*) FROM penjualan WHERE id_pengguna = ? AND status = 'dipesan') AS pesanan_saya, "
          + "(SELECT COUNT(*) FROM v_stok_produk s JOIN produk p ON p.id_produk = s.id_produk "
          + "    WHERE p.aktif = 1 AND s.stok_saat_ini > 0) AS tersedia, "
          + "(SELECT COUNT(*) FROM v_stok_produk s JOIN produk p ON p.id_produk = s.id_produk "
          + "    WHERE p.aktif = 1 AND s.stok_saat_ini <= 0) AS habis";

    public RingkasanPetugas ringkasanPetugas(int idPengguna) {
        Otorisasi.wajib(Izin.DASHBOARD_PETUGAS);
        idPengguna = Otorisasi.idPengguna();                     // petugas hanya melihat angka miliknya
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(SQL_RINGKASAN_PETUGAS)) {
            ps.setInt(1, idPengguna);
            ps.setInt(2, idPengguna);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new RingkasanPetugas(rs.getInt("jual_saya"), rs.getInt("pesanan_saya"),
                        rs.getInt("tersedia"), rs.getInt("habis"));
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat ringkasan petugas");
        }
    }

    public List<TransaksiTerbaru> transaksiTerbaru(int batas) {
        return transaksiTerbaru(batas, null);
    }

    /** Transaksi terbaru; bila {@code idPengguna} tidak null hanya milik pengguna tersebut. */
    public List<TransaksiTerbaru> transaksiTerbaru(int batas, Integer idPengguna) {
        Otorisasi.wajib(Izin.PENJUALAN_LIHAT);
        if (Session.getPengguna().isPetugas()) {
            idPengguna = Session.getPengguna().getIdPengguna();
        }
        String sql = "SELECT v.no_transaksi, v.tanggal, v.nama_pembeli, v.status, v.total_penjualan "
                + "FROM v_total_penjualan v JOIN penjualan j ON j.id_penjualan = v.id_penjualan "
                + (idPengguna == null ? "" : "WHERE j.id_pengguna = ? ")
                + "ORDER BY v.tanggal DESC, v.id_penjualan DESC LIMIT ?";
        List<TransaksiTerbaru> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            int urut = 1;
            if (idPengguna != null) {
                ps.setInt(urut++, idPengguna);
            }
            ps.setInt(urut, batas);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new TransaksiTerbaru(rs.getString("no_transaksi"),
                            rs.getDate("tanggal").toLocalDate(), rs.getString("nama_pembeli"),
                            rs.getString("status"), rs.getBigDecimal("total_penjualan")));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat transaksi terbaru");
        }
    }

    public List<StokProduk> stokProduk(int batas) {
        Otorisasi.wajib(Izin.STOK_LIHAT);
        String sql = "SELECT s.nama_produk, s.satuan, s.stok_saat_ini FROM v_stok_produk s "
                + "JOIN produk p ON p.id_produk = s.id_produk WHERE p.aktif = 1 "
                + "ORDER BY s.stok_saat_ini ASC, s.nama_produk LIMIT ?";
        List<StokProduk> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, batas);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new StokProduk(rs.getString("nama_produk"), rs.getString("satuan"),
                            rs.getBigDecimal("stok_saat_ini")));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat stok produk");
        }
    }

    /** Angka ringkasan Owner: penjualan, pembelian, dan produksi 30 hari terakhir serta peringatan stok. */
    public record RingkasanOwner(int transaksi30Hari, BigDecimal omzet30Hari, BigDecimal pembelian30Hari,
                                 int produksi30Hari, BigDecimal biayaProduksi30Hari,
                                 int bahanMenipis, int pesananMenunggu) {
    }

    private static final String SQL_OWNER =
            "SELECT (SELECT COUNT(*) FROM penjualan WHERE status = 'selesai' AND tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)), "
          + "(SELECT COALESCE(SUM(total_penjualan), 0) FROM v_total_penjualan WHERE status = 'selesai' "
          + "    AND tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)), "
          + "(SELECT COALESCE(SUM(jumlah * harga_satuan), 0) FROM pembelian_bahan WHERE tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)), "
          + "(SELECT COUNT(*) FROM produksi WHERE tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)), "
          + "(SELECT COALESCE(SUM(total_biaya), 0) FROM v_biaya_produksi WHERE tanggal >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)), "
          + "(SELECT COUNT(*) FROM v_stok_bahan WHERE stok_saat_ini <= stok_minimum), "
          + "(SELECT COUNT(*) FROM penjualan WHERE status = 'dipesan')";

    public RingkasanOwner ringkasanOwner() {
        Otorisasi.wajib(Izin.DASHBOARD_OWNER);
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(SQL_OWNER);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new RingkasanOwner(rs.getInt(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getInt(4),
                    rs.getBigDecimal(5), rs.getInt(6), rs.getInt(7));
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat ringkasan Owner");
        }
    }

    /** Bahan baku yang stoknya sudah di bawah atau sama dengan stok minimum (paling kritis lebih dulu). */
    public List<StokDao.StokBahan> bahanMenipis(int batas) {
        Otorisasi.wajib(Izin.STOK_LIHAT);
        String sql = "SELECT nama_bahan, satuan, stok_saat_ini, stok_minimum FROM v_stok_bahan "
                + "WHERE stok_saat_ini <= stok_minimum ORDER BY (stok_saat_ini - stok_minimum), nama_bahan LIMIT ?";
        List<StokDao.StokBahan> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, batas);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new StokDao.StokBahan(rs.getString(1), rs.getString(2), rs.getBigDecimal(3), rs.getBigDecimal(4)));
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat bahan menipis");
        }
        return hasil;
    }

    /** Omzet harian (transaksi selesai) untuk grafik Owner; hari tanpa penjualan bernilai 0. Urut dari hari terlama. */
    public java.util.Map<java.time.LocalDate, BigDecimal> penjualanHarian(int hari) {
        Otorisasi.wajib(Izin.DASHBOARD_OWNER);
        java.time.LocalDate awal = java.time.LocalDate.now().minusDays(hari - 1L);
        java.util.Map<java.time.LocalDate, BigDecimal> hasil = new java.util.LinkedHashMap<>();
        for (int i = 0; i < hari; i++) {
            hasil.put(awal.plusDays(i), BigDecimal.ZERO);
        }
        String sql = "SELECT tanggal, SUM(total_penjualan) FROM v_total_penjualan WHERE status = 'selesai' AND tanggal >= ? GROUP BY tanggal";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(awal));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.time.LocalDate tgl = rs.getDate(1).toLocalDate();
                    BigDecimal nilai = rs.getBigDecimal(2);
                    if (nilai != null && hasil.containsKey(tgl)) {
                        hasil.put(tgl, nilai);
                    }
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat grafik penjualan");
        }
        return hasil;
    }
}
