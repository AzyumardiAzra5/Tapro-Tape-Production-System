package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.ProdukRusak;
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

/** Produk rusak/gagal: mengurangi stok produk jadi. */
public class RusakDao {

    public void simpan(LocalDate tanggal, int idProduk, Integer idProduksi, BigDecimal jumlah, String penyebab) {
        Otorisasi.wajib(Izin.RUSAK_CATAT);
        if (tanggal == null) {
            throw new DaoException("Tanggal wajib diisi.");
        }
        if (jumlah == null || jumlah.signum() <= 0) {
            throw new DaoException("Jumlah produk rusak harus lebih dari 0.");
        }
        Connection k = null;
        String ringkas;
        try {
            k = Transaksi.mulai();
            String nama;
            try (PreparedStatement ps = k.prepareStatement("SELECT nama_produk FROM produk WHERE id_produk = ? FOR UPDATE")) {
                ps.setInt(1, idProduk);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DaoException("Produk tidak ditemukan.");
                    }
                    nama = rs.getString(1);
                }
            }
            try (PreparedStatement ps = k.prepareStatement("SELECT stok_saat_ini FROM v_stok_produk WHERE id_produk = ?")) {
                ps.setInt(1, idProduk);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getBigDecimal(1).compareTo(jumlah) < 0) {
                        throw new DaoException("Stok " + nama + " tidak mencukupi. Tersedia "
                                + Format.angka(rs.getBigDecimal(1)) + ", dicatat rusak " + Format.angka(jumlah) + ".");
                    }
                }
            }
            if (idProduksi != null) {
                try (PreparedStatement ps = k.prepareStatement("SELECT id_produk FROM produksi WHERE id_produksi = ?")) {
                    ps.setInt(1, idProduksi);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) != idProduk) {
                            throw new DaoException("Batch produksi yang dipilih bukan batch untuk produk ini.");
                        }
                    }
                }
            }
            try (PreparedStatement ps = k.prepareStatement(
                    "INSERT INTO produk_rusak (tanggal, id_produk, id_produksi, jumlah, penyebab, id_pengguna) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setDate(1, Date.valueOf(tanggal));
                ps.setInt(2, idProduk);
                if (idProduksi == null) {
                    ps.setNull(3, java.sql.Types.INTEGER);
                } else {
                    ps.setInt(3, idProduksi);
                }
                ps.setBigDecimal(4, jumlah);
                ps.setString(5, penyebab == null || penyebab.isBlank() ? null : penyebab.trim());
                ps.setInt(6, Otorisasi.idPengguna());
                ps.executeUpdate();
            }
            k.commit();
            ringkas = nama + " x " + Format.angka(jumlah);
        } catch (SQLException e) {
            Transaksi.batalkan(k);
            throw DaoException.dari(e, "menyimpan produk rusak");
        } catch (RuntimeException e) {
            Transaksi.batalkan(k);
            throw e;
        } finally {
            Transaksi.tutup(k);
        }
        LogDao.catat("RUSAK", ringkas);
    }

    public List<ProdukRusak> cari(String kata, LocalDate dari, LocalDate sampai) {
        Otorisasi.wajib(Izin.TRANSAKSI_LIHAT);
        String sql = "SELECT r.id_rusak, r.tanggal, r.id_produk, p.nama_produk, p.satuan, r.id_produksi, x.kode_produksi, "
                + "r.jumlah, r.penyebab, u.nama_lengkap "
                + "FROM produk_rusak r JOIN produk p ON p.id_produk = r.id_produk JOIN pengguna u ON u.id_pengguna = r.id_pengguna "
                + "LEFT JOIN produksi x ON x.id_produksi = r.id_produksi "
                + "WHERE (p.nama_produk LIKE ? OR COALESCE(r.penyebab,'') LIKE ? OR COALESCE(x.kode_produksi,'') LIKE ?) "
                + "AND (? IS NULL OR r.tanggal >= ?) AND (? IS NULL OR r.tanggal <= ?) "
                + "ORDER BY r.tanggal DESC, r.id_rusak DESC";
        List<ProdukRusak> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, pola);
            Date d1 = dari == null ? null : Date.valueOf(dari);
            Date d2 = sampai == null ? null : Date.valueOf(sampai);
            ps.setDate(4, d1);
            ps.setDate(5, d1);
            ps.setDate(6, d2);
            ps.setDate(7, d2);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idProd = rs.getInt(6);
                    Integer idProduksi = rs.wasNull() ? null : idProd;
                    hasil.add(new ProdukRusak(rs.getInt(1), rs.getDate(2).toLocalDate(), rs.getInt(3), rs.getString(4),
                            rs.getString(5), idProduksi, rs.getString(7), rs.getBigDecimal(8), rs.getString(9), rs.getString(10)));
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat produk rusak");
        }
        return hasil;
    }

    /** Menghapus catatan salah input; stok produk otomatis kembali karena dihitung dari view. */
    public void hapus(int idRusak) {
        Otorisasi.wajib(Izin.RUSAK_CATAT);
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("DELETE FROM produk_rusak WHERE id_rusak = ?")) {
            ps.setInt(1, idRusak);
            if (ps.executeUpdate() == 0) {
                throw new DaoException("Data produk rusak tidak ditemukan.");
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "menghapus produk rusak");
        }
        LogDao.catat("RUSAK", "hapus catatan #" + idRusak);
    }
}
