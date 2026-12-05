package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.Pengguna;
import com.tapro.util.Session;
import com.tapro.util.DBConnection;
import com.tapro.util.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Akses data tabel pengguna. Seluruh query memakai PreparedStatement. */
public class PenggunaDao implements CrudDao<Pengguna> {

    private static final String KOLOM = "id_pengguna, nama_lengkap, username, password_hash, peran, aktif";

    /** Mencari pengguna berdasarkan username (untuk login); null bila tidak ada. */
    public Pengguna cariByUsername(String username) {
        String sql = "SELECT " + KOLOM + " FROM pengguna WHERE username = ?";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? petakan(rs) : null;
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memeriksa pengguna");
        }
    }

    @Override
    public List<Pengguna> cari(String kata, String filter) {
        Otorisasi.wajib(Izin.PENGGUNA_KELOLA);
        String sql = "SELECT " + KOLOM + " FROM pengguna "
                + "WHERE (nama_lengkap LIKE ? OR username LIKE ?) AND (? IS NULL OR peran = ?) "
                + "ORDER BY nama_lengkap";
        List<Pengguna> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, filter);
            ps.setString(4, filter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(petakan(rs));
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat data pengguna");
        }
        return hasil;
    }

    @Override
    public void tambah(Pengguna p) {
        Otorisasi.wajib(Izin.PENGGUNA_KELOLA);
        periksaPeran(p.getPeran());
        String sql = "INSERT INTO pengguna (nama_lengkap, username, password_hash, peran, aktif) VALUES (?, ?, ?, ?, ?)";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, p.getNamaLengkap());
            ps.setString(2, p.getUsername());
            ps.setString(3, PasswordUtil.hash(p.getPasswordBaru()));   // kata sandi selalu di-hash sebelum disimpan
            ps.setString(4, p.getPeran());
            ps.setBoolean(5, p.isAktif());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menambah pengguna");
        }
        LogDao.catat("PENGGUNA_TAMBAH", p.getUsername() + " (" + p.getPeran() + ")");
    }

    @Override
    public void ubah(Pengguna p) {
        Otorisasi.wajib(Izin.PENGGUNA_KELOLA);
        periksaPeran(p.getPeran());
        Pengguna lama = cariById(p.getIdPengguna());
        if (lama == null) {
            throw new DaoException("Pengguna tidak ditemukan.");
        }
        Pengguna saya = Session.getPengguna();
        if (saya != null && saya.getIdPengguna() == p.getIdPengguna() && (!p.isAktif() || !p.isAdmin())) {
            throw new DaoException("Akun yang sedang dipakai tidak boleh dinonaktifkan atau diturunkan perannya.");
        }
        boolean adminAktifLama = lama.isAdmin() && lama.isAktif();
        boolean adminAktifBaru = p.isAdmin() && p.isAktif();
        if (adminAktifLama && !adminAktifBaru && jumlahAdminAktif() <= 1) {
            throw new DaoException("Minimal harus ada satu akun Admin IT yang aktif.");
        }
        boolean gantiSandi = p.getPasswordBaru() != null && !p.getPasswordBaru().isEmpty();
        String sql = gantiSandi
                ? "UPDATE pengguna SET nama_lengkap = ?, username = ?, peran = ?, aktif = ?, password_hash = ? WHERE id_pengguna = ?"
                : "UPDATE pengguna SET nama_lengkap = ?, username = ?, peran = ?, aktif = ? WHERE id_pengguna = ?";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setString(1, p.getNamaLengkap());
            ps.setString(2, p.getUsername());
            ps.setString(3, p.getPeran());
            ps.setBoolean(4, p.isAktif());
            if (gantiSandi) {
                ps.setString(5, PasswordUtil.hash(p.getPasswordBaru()));
                ps.setInt(6, p.getIdPengguna());
            } else {
                ps.setInt(5, p.getIdPengguna());
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "mengubah pengguna");
        }
        LogDao.catat("PENGGUNA_UBAH", p.getUsername() + " (" + p.getPeran() + (p.isAktif() ? ", aktif" : ", nonaktif")
                + (gantiSandi ? ", sandi diganti" : "") + ")");
    }

    @Override
    public void hapus(int id) {
        Otorisasi.wajib(Izin.PENGGUNA_KELOLA);
        Pengguna lama = cariById(id);
        if (lama == null) {
            throw new DaoException("Pengguna tidak ditemukan.");
        }
        Pengguna saya = Session.getPengguna();
        if (saya != null && saya.getIdPengguna() == id) {
            throw new DaoException("Akun yang sedang dipakai tidak dapat dihapus.");
        }
        if (lama.isAdmin() && lama.isAktif() && jumlahAdminAktif() <= 1) {
            throw new DaoException("Minimal harus ada satu akun Admin IT yang aktif.");
        }
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("DELETE FROM pengguna WHERE id_pengguna = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DaoException.dari(e, "menghapus pengguna");
        }
        LogDao.catat("PENGGUNA_HAPUS", lama.getUsername());
    }

    private static void periksaPeran(String peran) {
        if (!Pengguna.OWNER.equals(peran) && !Pengguna.ADMIN.equals(peran) && !Pengguna.PETUGAS.equals(peran)) {
            throw new DaoException("Peran tidak dikenal: " + peran);
        }
    }

    /** Mencari pengguna berdasarkan id; null bila tidak ada. */
    public Pengguna cariById(int id) {
        String sql = "SELECT " + KOLOM + " FROM pengguna WHERE id_pengguna = ?";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? petakan(rs) : null;
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memeriksa pengguna");
        }
    }

    /** Jumlah akun Admin IT yang aktif. */
    public int jumlahAdminAktif() {
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("SELECT COUNT(*) FROM pengguna WHERE peran = 'admin' AND aktif = 1");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw DaoException.dari(e, "menghitung admin aktif");
        }
    }

    /** Ringkasan akun untuk dashboard Admin IT: total, aktif, per peran, dan login gagal 24 jam terakhir. */
    public record RingkasanAkun(int total, int aktif, int owner, int admin, int petugas, int loginGagal24Jam, int login24Jam) {
    }

    public RingkasanAkun ringkasan() {
        Otorisasi.wajib(Izin.DASHBOARD_ADMIN);
        String sql = "SELECT COUNT(*), COALESCE(SUM(aktif = 1),0), COALESCE(SUM(peran='owner'),0), "
                + "COALESCE(SUM(peran='admin'),0), COALESCE(SUM(peran='petugas'),0), "
                + "(SELECT COUNT(*) FROM log_aktivitas WHERE aksi = 'LOGIN_GAGAL' AND waktu >= DATE_SUB(NOW(), INTERVAL 24 HOUR)), "
                + "(SELECT COUNT(*) FROM log_aktivitas WHERE aksi = 'LOGIN' AND waktu >= DATE_SUB(NOW(), INTERVAL 24 HOUR)) "
                + "FROM pengguna";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new RingkasanAkun(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getInt(6), rs.getInt(7));
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat ringkasan akun");
        }
    }

    private Pengguna petakan(ResultSet rs) throws SQLException {
        Pengguna p = new Pengguna();
        p.setIdPengguna(rs.getInt("id_pengguna"));
        p.setNamaLengkap(rs.getString("nama_lengkap"));
        p.setUsername(rs.getString("username"));
        p.setPasswordHash(rs.getString("password_hash"));
        p.setPeran(rs.getString("peran"));
        p.setAktif(rs.getBoolean("aktif"));
        return p;
    }
}
