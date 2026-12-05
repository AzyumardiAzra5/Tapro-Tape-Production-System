package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.Pengguna;
import com.tapro.util.DBConnection;
import com.tapro.util.Session;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Jejak audit (tabel log_aktivitas). Pencatatan bersifat best-effort: kegagalan log tidak boleh menggagalkan proses utama. */
public class LogDao {

    public record Log(long id, LocalDateTime waktu, String username, String aksi, String keterangan) {
    }

    /** Aksi yang termasuk aktivitas operasional bisnis (boleh dipantau Owner). */
    public static final String[] AKSI_OPERASIONAL = {"PENJUALAN_BARU", "PENJUALAN_STATUS", "PEMBELIAN", "PRODUKSI", "RUSAK"};

    /** Mencatat aksi oleh pengguna yang sedang masuk (atau tanpa pengguna bila belum ada sesi). */
    public static void catat(String aksi, String keterangan) {
        Pengguna p = Session.getPengguna();
        catat(p == null ? null : p.getIdPengguna(), p == null ? null : p.getUsername(), aksi, keterangan);
    }

    /** Mencatat aksi untuk pengguna tertentu (dipakai saat login, ketika sesi belum terbentuk). */
    public static void catat(Integer idPengguna, String username, String aksi, String keterangan) {
        String sql = "INSERT INTO log_aktivitas (id_pengguna, username, aksi, keterangan) VALUES (?, ?, ?, ?)";
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            if (idPengguna == null) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, idPengguna);
            }
            ps.setString(2, username == null ? null : cuplik(username, 30));
            ps.setString(3, aksi);
            ps.setString(4, keterangan == null ? null : cuplik(keterangan, 255));
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Peringatan: log aktivitas gagal dicatat: " + e.getMessage());
        }
    }

    private static String cuplik(String s, int maks) {
        return s.length() <= maks ? s : s.substring(0, maks);
    }

    /** Audit lengkap (Admin IT): kata mencari pada username/aksi/keterangan; aksi null = semua; rentang tanggal opsional. */
    public List<Log> cari(String kata, String aksi, LocalDate dari, LocalDate sampai, int batas) {
        Otorisasi.wajib(Izin.AUDIT_LIHAT);
        String sql = "SELECT id_log, waktu, username, aksi, keterangan FROM log_aktivitas "
                + "WHERE (COALESCE(username,'') LIKE ? OR aksi LIKE ? OR COALESCE(keterangan,'') LIKE ?) "
                + "AND (? IS NULL OR aksi = ?) AND (? IS NULL OR waktu >= ?) AND (? IS NULL OR waktu < ?) "
                + "ORDER BY id_log DESC LIMIT ?";
        List<Log> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, pola);
            ps.setString(4, aksi);
            ps.setString(5, aksi);
            Timestamp t1 = dari == null ? null : Timestamp.valueOf(dari.atStartOfDay());
            Timestamp t2 = sampai == null ? null : Timestamp.valueOf(sampai.plusDays(1).atStartOfDay());
            ps.setTimestamp(6, t1);
            ps.setTimestamp(7, t1);
            ps.setTimestamp(8, t2);
            ps.setTimestamp(9, t2);
            ps.setInt(10, batas);
            baca(ps, hasil);
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat log aktivitas");
        }
        return hasil;
    }

    /** Aktivitas operasional terbaru untuk pemantauan Owner (tanpa login dan administrasi akun). */
    public List<Log> operasionalTerbaru(int batas) {
        Otorisasi.wajib(Izin.DASHBOARD_OWNER);
        String sql = "SELECT id_log, waktu, username, aksi, keterangan FROM log_aktivitas "
                + "WHERE aksi IN ('PENJUALAN_BARU','PENJUALAN_STATUS','PEMBELIAN','PRODUKSI','RUSAK') "
                + "ORDER BY id_log DESC LIMIT ?";
        List<Log> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, batas);
            baca(ps, hasil);
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat aktivitas operasional");
        }
        return hasil;
    }

    /** Aktivitas login dan akun terbaru untuk dashboard Admin IT. */
    public List<Log> sistemTerbaru(int batas) {
        Otorisasi.wajib(Izin.AUDIT_LIHAT);
        String sql = "SELECT id_log, waktu, username, aksi, keterangan FROM log_aktivitas "
                + "WHERE aksi NOT IN ('PENJUALAN_BARU','PENJUALAN_STATUS','PEMBELIAN','PRODUKSI','RUSAK') "
                + "ORDER BY id_log DESC LIMIT ?";
        List<Log> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, batas);
            baca(ps, hasil);
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat aktivitas sistem");
        }
        return hasil;
    }

    private static void baca(PreparedStatement ps, List<Log> hasil) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(new Log(rs.getLong("id_log"), rs.getTimestamp("waktu").toLocalDateTime(),
                        rs.getString("username"), rs.getString("aksi"), rs.getString("keterangan")));
            }
        }
    }
}
