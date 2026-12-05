package com.tapro.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Penyedia koneksi basis data. Pengaturan dibaca dari berkas eksternal
 * config.properties (di folder kerja) sehingga dapat diubah tanpa kompilasi ulang.
 */
public final class DBConnection {

    private static final String FILE_KONFIGURASI = "config.properties";
    private static Properties konfigurasi;

    private DBConnection() {
    }

    private static synchronized Properties muatKonfigurasi() throws SQLException {
        if (konfigurasi == null) {
            Properties p = new Properties();
            try (FileInputStream in = new FileInputStream(FILE_KONFIGURASI)) {
                p.load(in);
            } catch (IOException e) {
                throw new SQLException("Berkas " + FILE_KONFIGURASI
                        + " tidak ditemukan di folder aplikasi.", e);
            }
            konfigurasi = p;
        }
        return konfigurasi;
    }

    /** Membuka koneksi baru. Pemanggil wajib menutupnya (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        Properties p = muatKonfigurasi();
        return DriverManager.getConnection(
                p.getProperty("db.url"),
                p.getProperty("db.user", "root"),
                p.getProperty("db.password", ""));
    }
}
