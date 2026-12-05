package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.BahanBaku;
import com.tapro.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Akses data tabel bahan_baku; stok saat ini dibaca dari view v_stok_bahan. */
public class BahanBakuDao implements CrudDao<BahanBaku> {

    /** Filter berupa satuan bahan (misalnya kg); null berarti semua satuan. */
    @Override
    public List<BahanBaku> cari(String kata, String filter) {
        Otorisasi.wajib(Izin.MASTER_LIHAT);
        String sql = "SELECT b.id_bahan, b.nama_bahan, b.satuan, b.stok_minimum, s.stok_saat_ini "
                + "FROM bahan_baku b JOIN v_stok_bahan s ON s.id_bahan = b.id_bahan "
                + "WHERE b.nama_bahan LIKE ? AND (? IS NULL OR b.satuan = ?) ORDER BY b.nama_bahan";
        List<BahanBaku> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, "%" + kata + "%");
            ps.setString(2, filter);
            ps.setString(3, filter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BahanBaku b = new BahanBaku();
                    b.setIdBahan(rs.getInt("id_bahan"));
                    b.setNamaBahan(rs.getString("nama_bahan"));
                    b.setSatuan(rs.getString("satuan"));
                    b.setStokMinimum(rs.getBigDecimal("stok_minimum"));
                    b.setStokSaatIni(rs.getBigDecimal("stok_saat_ini"));
                    hasil.add(b);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat data bahan baku");
        }
        return hasil;
    }

    @Override
    public void tambah(BahanBaku b) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        String sql = "INSERT INTO bahan_baku (nama_bahan, satuan, stok_minimum) VALUES (?, ?, ?)";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, b.getNamaBahan());
            ps.setString(2, b.getSatuan());
            ps.setBigDecimal(3, b.getStokMinimum());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menambah bahan baku");
        }
    }

    @Override
    public void ubah(BahanBaku b) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        String sql = "UPDATE bahan_baku SET nama_bahan = ?, satuan = ?, stok_minimum = ? WHERE id_bahan = ?";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, b.getNamaBahan());
            ps.setString(2, b.getSatuan());
            ps.setBigDecimal(3, b.getStokMinimum());
            ps.setInt(4, b.getIdBahan());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "mengubah bahan baku");
        }
    }

    @Override
    public void hapus(int id) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("DELETE FROM bahan_baku WHERE id_bahan = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menghapus bahan baku");
        }
    }
}
