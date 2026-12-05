package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.PembelianBahan;
import com.tapro.util.DBConnection;
import com.tapro.util.Format;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Pembelian bahan baku: menambah stok bahan (stok dihitung oleh view v_stok_bahan). */
public class PembelianDao {

    /** Mencatat pembelian. Field id, nama, dan petugas pada {@code b} diabaikan; pencatat = pengguna yang masuk. */
    public void simpan(PembelianBahan b) {
        Otorisasi.wajib(Izin.PEMBELIAN_CATAT);
        if (b.tanggal() == null) {
            throw new DaoException("Tanggal pembelian wajib diisi.");
        }
        if (b.jumlah() == null || b.jumlah().signum() <= 0) {
            throw new DaoException("Jumlah pembelian harus lebih dari 0.");
        }
        if (b.hargaSatuan() == null || b.hargaSatuan().signum() < 0) {
            throw new DaoException("Harga satuan tidak boleh negatif.");
        }
        String ringkas;
        Connection k = null;
        try {
            k = Transaksi.mulai();
            String nama;
            String satuan;
            try (PreparedStatement ps = k.prepareStatement("SELECT nama_bahan, satuan FROM bahan_baku WHERE id_bahan = ? FOR UPDATE")) {
                ps.setInt(1, b.idBahan());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DaoException("Bahan baku tidak ditemukan.");
                    }
                    nama = rs.getString(1);
                    satuan = rs.getString(2);
                }
            }
            String sql = "INSERT INTO pembelian_bahan (tanggal, id_bahan, id_pemasok, jumlah, harga_satuan, id_pengguna, keterangan) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = k.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(b.tanggal()));
                ps.setInt(2, b.idBahan());
                ps.setInt(3, b.idPemasok());
                ps.setBigDecimal(4, b.jumlah());
                ps.setBigDecimal(5, b.hargaSatuan());
                ps.setInt(6, Otorisasi.idPengguna());
                ps.setString(7, b.keterangan());
                ps.executeUpdate();
            }
            k.commit();
            ringkas = nama + " " + Format.angka(b.jumlah()) + " " + satuan + " @ " + Format.rupiah(b.hargaSatuan());
        } catch (SQLException e) {
            Transaksi.batalkan(k);
            throw DaoException.dari(e, "menyimpan pembelian bahan");
        } catch (RuntimeException e) {
            Transaksi.batalkan(k);
            throw e;
        } finally {
            Transaksi.tutup(k);
        }
        LogDao.catat("PEMBELIAN", ringkas);
    }

    /** Mencari pembelian berdasarkan nama bahan/pemasok; rentang tanggal opsional (null = tanpa batas). */
    public List<PembelianBahan> cari(String kata, LocalDate dari, LocalDate sampai) {
        Otorisasi.wajib(Izin.TRANSAKSI_LIHAT);
        String sql = "SELECT p.id_pembelian, p.tanggal, p.id_bahan, b.nama_bahan, b.satuan, p.id_pemasok, s.nama_pemasok, "
                + "p.jumlah, p.harga_satuan, u.nama_lengkap, p.keterangan "
                + "FROM pembelian_bahan p JOIN bahan_baku b ON b.id_bahan = p.id_bahan "
                + "JOIN pemasok s ON s.id_pemasok = p.id_pemasok JOIN pengguna u ON u.id_pengguna = p.id_pengguna "
                + "WHERE (b.nama_bahan LIKE ? OR s.nama_pemasok LIKE ?) "
                + "AND (? IS NULL OR p.tanggal >= ?) AND (? IS NULL OR p.tanggal <= ?) "
                + "ORDER BY p.tanggal DESC, p.id_pembelian DESC";
        List<PembelianBahan> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            Date d1 = dari == null ? null : Date.valueOf(dari);
            Date d2 = sampai == null ? null : Date.valueOf(sampai);
            ps.setDate(3, d1);
            ps.setDate(4, d1);
            ps.setDate(5, d2);
            ps.setDate(6, d2);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new PembelianBahan(rs.getInt(1), rs.getDate(2).toLocalDate(), rs.getInt(3), rs.getString(4),
                            rs.getString(5), rs.getInt(6), rs.getString(7), rs.getBigDecimal(8), rs.getBigDecimal(9),
                            rs.getString(10), rs.getString(11)));
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat pembelian bahan");
        }
        return hasil;
    }

    /**
     * Membatalkan (menghapus) pembelian yang salah catat. Ditolak bila stok bahan tersebut akan menjadi
     * negatif, yaitu bila bahan hasil pembelian ini sudah terpakai produksi.
     */
    public void hapus(int idPembelian) {
        Otorisasi.wajib(Izin.PEMBELIAN_CATAT);
        Connection k = null;
        String ringkas;
        try {
            k = Transaksi.mulai();
            int idBahan;
            BigDecimal jumlah;
            try (PreparedStatement ps = k.prepareStatement(
                    "SELECT id_bahan, jumlah FROM pembelian_bahan WHERE id_pembelian = ? FOR UPDATE")) {
                ps.setInt(1, idPembelian);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DaoException("Data pembelian tidak ditemukan.");
                    }
                    idBahan = rs.getInt(1);
                    jumlah = rs.getBigDecimal(2);
                }
            }
            try (PreparedStatement kunci = k.prepareStatement("SELECT 1 FROM bahan_baku WHERE id_bahan = ? FOR UPDATE")) {
                kunci.setInt(1, idBahan);
                kunci.executeQuery().close();
            }
            try (PreparedStatement ps = k.prepareStatement("SELECT nama_bahan, stok_saat_ini FROM v_stok_bahan WHERE id_bahan = ?")) {
                ps.setInt(1, idBahan);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getBigDecimal(2).subtract(jumlah).signum() < 0) {
                        throw new DaoException("Pembelian tidak dapat dibatalkan: bahan " + rs.getString(1)
                                + " dari pembelian ini sudah dipakai produksi.");
                    }
                    ringkas = "hapus pembelian " + rs.getString(1) + " " + Format.angka(jumlah);
                }
            }
            try (PreparedStatement ps = k.prepareStatement("DELETE FROM pembelian_bahan WHERE id_pembelian = ?")) {
                ps.setInt(1, idPembelian);
                ps.executeUpdate();
            }
            k.commit();
        } catch (SQLException e) {
            Transaksi.batalkan(k);
            throw DaoException.dari(e, "membatalkan pembelian");
        } catch (RuntimeException e) {
            Transaksi.batalkan(k);
            throw e;
        } finally {
            Transaksi.tutup(k);
        }
        LogDao.catat("PEMBELIAN", ringkas);
    }
}
