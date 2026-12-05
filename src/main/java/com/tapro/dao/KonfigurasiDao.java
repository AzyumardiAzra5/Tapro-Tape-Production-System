package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Konfigurasi aplikasi (tabel konfigurasi). Semua pengguna boleh membaca; hanya Admin IT yang mengubah. */
public class KonfigurasiDao {

    public static final String NAMA_USAHA = "nama_usaha";
    public static final String ALAMAT_USAHA = "alamat_usaha";
    public static final String TELEPON_USAHA = "telepon_usaha";
    public static final String LOKASI_MYSQLDUMP = "lokasi_mysqldump";

    public Map<String, String> semua() {
        Map<String, String> hasil = new LinkedHashMap<>();
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("SELECT kunci, nilai FROM konfigurasi ORDER BY kunci");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.put(rs.getString(1), rs.getString(2));
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat konfigurasi");
        }
        return hasil;
    }

    public String ambil(String kunci, String bawaan) {
        return semua().getOrDefault(kunci, bawaan);
    }

    /** Menyimpan beberapa pengaturan sekaligus dalam satu transaksi. */
    public void simpan(Map<String, String> nilai) {
        Otorisasi.wajib(Izin.KONFIGURASI_UBAH);
        String sql = "INSERT INTO konfigurasi (kunci, nilai) VALUES (?, ?) ON DUPLICATE KEY UPDATE nilai = VALUES(nilai)";
        Connection k = null;
        try {
            k = DBConnection.getConnection();
            k.setAutoCommit(false);
            try (PreparedStatement ps = k.prepareStatement(sql)) {
                for (Map.Entry<String, String> e : nilai.entrySet()) {
                    ps.setString(1, e.getKey());
                    ps.setString(2, e.getValue());
                    ps.executeUpdate();
                }
            }
            k.commit();
        } catch (SQLException e) {
            try {
                if (k != null) {
                    k.rollback();
                }
            } catch (SQLException ignored) {
                // koneksi sudah terputus
            }
            throw DaoException.dari(e, "menyimpan konfigurasi");
        } finally {
            try {
                if (k != null) {
                    k.setAutoCommit(true);
                    k.close();
                }
            } catch (SQLException ignored) {
                // koneksi sudah tertutup
            }
        }
        LogDao.catat("KONFIGURASI", "Pengaturan aplikasi diperbarui");
    }

    /** Mencadangkan seluruh database ke berkas SQL (hanya Admin IT). Mengembalikan ukuran berkas. */
    public long cadangkan(java.io.File tujuan) {
        Otorisasi.wajib(Izin.DATABASE_KELOLA);
        try {
            long ukuran = com.tapro.util.CadanganDatabase.cadangkan(ambil(LOKASI_MYSQLDUMP, ""), tujuan);
            LogDao.catat("BACKUP", tujuan.getName() + " (" + ukuran + " byte)");
            return ukuran;
        } catch (java.io.IOException e) {
            throw new DaoException(e.getMessage(), e);
        }
    }
}
