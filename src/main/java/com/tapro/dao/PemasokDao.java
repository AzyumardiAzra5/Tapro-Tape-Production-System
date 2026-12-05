package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.Pemasok;
import com.tapro.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Akses data tabel pemasok. */
public class PemasokDao implements CrudDao<Pemasok> {

    @Override
    public List<Pemasok> cari(String kata, String filter) {
        Otorisasi.wajib(Izin.MASTER_LIHAT);
        String sql = "SELECT id_pemasok, nama_pemasok, no_telp, alamat FROM pemasok "
                + "WHERE nama_pemasok LIKE ? OR no_telp LIKE ? OR alamat LIKE ? ORDER BY nama_pemasok";
        List<Pemasok> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, pola);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pemasok p = new Pemasok();
                    p.setIdPemasok(rs.getInt("id_pemasok"));
                    p.setNamaPemasok(rs.getString("nama_pemasok"));
                    p.setNoTelp(rs.getString("no_telp"));
                    p.setAlamat(rs.getString("alamat"));
                    hasil.add(p);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat data pemasok");
        }
        return hasil;
    }

    @Override
    public void tambah(Pemasok p) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        String sql = "INSERT INTO pemasok (nama_pemasok, no_telp, alamat) VALUES (?, ?, ?)";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, p.getNamaPemasok());
            ps.setString(2, p.getNoTelp());
            ps.setString(3, p.getAlamat());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menambah pemasok");
        }
    }

    @Override
    public void ubah(Pemasok p) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        String sql = "UPDATE pemasok SET nama_pemasok = ?, no_telp = ?, alamat = ? WHERE id_pemasok = ?";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, p.getNamaPemasok());
            ps.setString(2, p.getNoTelp());
            ps.setString(3, p.getAlamat());
            ps.setInt(4, p.getIdPemasok());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "mengubah pemasok");
        }
    }

    @Override
    public void hapus(int id) {
        Otorisasi.wajib(Izin.MASTER_UBAH);
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("DELETE FROM pemasok WHERE id_pemasok = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menghapus pemasok");
        }
    }
}
