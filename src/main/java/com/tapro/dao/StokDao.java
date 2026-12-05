package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.util.DBConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Akses data stok (hanya membaca). Stok dihitung oleh view, bukan disimpan pada kolom. */
public class StokDao {

    public record StokBahan(String nama, String satuan, BigDecimal stok, BigDecimal minimum) {
        public boolean menipis() {
            return stok.compareTo(minimum) <= 0;
        }
    }

    public record StokProdukJadi(String nama, String satuan, BigDecimal stok) {
    }

    public List<StokBahan> bahan(String kata) {
        Otorisasi.wajib(Izin.STOK_LIHAT);
        String sql = "SELECT nama_bahan, satuan, stok_saat_ini, stok_minimum FROM v_stok_bahan "
                + "WHERE nama_bahan LIKE ? ORDER BY nama_bahan";
        List<StokBahan> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, "%" + kata + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new StokBahan(rs.getString("nama_bahan"), rs.getString("satuan"),
                            rs.getBigDecimal("stok_saat_ini"), rs.getBigDecimal("stok_minimum")));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat stok bahan baku");
        }
    }

    public List<StokProdukJadi> produk(String kata) {
        Otorisasi.wajib(Izin.STOK_LIHAT);
        String sql = "SELECT s.nama_produk, s.satuan, s.stok_saat_ini FROM v_stok_produk s "
                + "JOIN produk p ON p.id_produk = s.id_produk WHERE p.aktif = 1 AND s.nama_produk LIKE ? "
                + "ORDER BY s.nama_produk";
        List<StokProdukJadi> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, "%" + kata + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new StokProdukJadi(rs.getString("nama_produk"), rs.getString("satuan"),
                            rs.getBigDecimal("stok_saat_ini")));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat stok produk jadi");
        }
    }
}
