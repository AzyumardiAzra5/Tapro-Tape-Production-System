package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.Produk;
import com.tapro.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** Akses data tabel produk; stok saat ini dibaca dari view v_stok_produk. */
public class ProdukDao implements CrudDao<Produk> {

    private static final String DASAR = "SELECT p.id_produk, p.nama_produk, p.satuan, p.harga_jual, p.aktif, s.stok_saat_ini "
            + "FROM produk p JOIN v_stok_produk s ON s.id_produk = p.id_produk ";

    /** Filter berupa status: "Aktif" atau "Nonaktif"; null berarti semua. */
    @Override
    public List<Produk> cari(String kata, String filter) {
        Otorisasi.wajib(Izin.MASTER_LIHAT);
        Integer aktif = "Aktif".equals(filter) ? Integer.valueOf(1) : "Nonaktif".equals(filter) ? Integer.valueOf(0) : null;
        String sql = DASAR + "WHERE p.nama_produk LIKE ? AND (? IS NULL OR p.aktif = ?) ORDER BY p.nama_produk";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, "%" + kata + "%");
            ps.setObject(2, aktif, Types.INTEGER);
            ps.setObject(3, aktif, Types.INTEGER);
            return baca(ps);
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat data produk");
        }
    }

    /** Produk yang dijual (aktif), beserta stok terkini, untuk pilihan pada form penjualan. */
    public List<Produk> daftarAktifDenganStok() {
        Otorisasi.wajib(Izin.MASTER_LIHAT);
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement(DASAR + "WHERE p.aktif = 1 ORDER BY p.nama_produk")) {
            return baca(ps);
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat daftar produk");
        }
    }

    private List<Produk> baca(PreparedStatement ps) throws SQLException {
        List<Produk> hasil = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Produk p = new Produk();
                p.setIdProduk(rs.getInt("id_produk"));
                p.setNamaProduk(rs.getString("nama_produk"));
                p.setSatuan(rs.getString("satuan"));
                p.setHargaJual(rs.getBigDecimal("harga_jual"));
                p.setAktif(rs.getBoolean("aktif"));
                p.setStokSaatIni(rs.getBigDecimal("stok_saat_ini"));
                hasil.add(p);
            }
        }
        return hasil;
    }

    @Override
    public void tambah(Produk p) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        String sql = "INSERT INTO produk (nama_produk, satuan, harga_jual, aktif) VALUES (?, ?, ?, ?)";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, p.getNamaProduk());
            ps.setString(2, p.getSatuan());
            ps.setBigDecimal(3, p.getHargaJual());
            ps.setBoolean(4, p.isAktif());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menambah produk");
        }
    }

    @Override
    public void ubah(Produk p) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        String sql = "UPDATE produk SET nama_produk = ?, satuan = ?, harga_jual = ?, aktif = ? WHERE id_produk = ?";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, p.getNamaProduk());
            ps.setString(2, p.getSatuan());
            ps.setBigDecimal(3, p.getHargaJual());
            ps.setBoolean(4, p.isAktif());
            ps.setInt(5, p.getIdProduk());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "mengubah produk");
        }
    }

    @Override
    public void hapus(int id) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("DELETE FROM produk WHERE id_produk = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menghapus produk");
        }
    }
}
