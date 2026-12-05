package com.tapro.util;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.io.FileInputStream;

/**
 * Cadangan basis data memakai mysqldump/mariadb-dump yang ada di komputer pengguna (XAMPP menyertakannya).
 * Lokasi program dapat diatur Admin IT pada menu Konfigurasi; bila kosong dicari di PATH.
 */
public final class CadanganDatabase {

    private CadanganDatabase() {
    }

    /** Menjalankan dump ke {@code tujuan}. Mengembalikan ukuran berkas (byte); melempar IOException bila gagal. */
    public static long cadangkan(String lokasiProgram, File tujuan) throws IOException {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("config.properties")) {
            p.load(in);
        }
        String url = p.getProperty("db.url", "");
        String user = p.getProperty("db.user", "root");
        String sandi = p.getProperty("db.password", "");
        URI uri = URI.create(url.startsWith("jdbc:") ? url.substring(5) : url);
        String host = uri.getHost() == null ? "localhost" : uri.getHost();
        int port = uri.getPort() < 0 ? 3306 : uri.getPort();
        String db = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
        if (db.isEmpty()) {
            throw new IOException("Nama database tidak ditemukan pada db.url di config.properties.");
        }

        List<String> perintah = new ArrayList<>();
        perintah.add(lokasiProgram == null || lokasiProgram.isBlank() ? "mysqldump" : lokasiProgram.trim());
        perintah.add("--host=" + host);
        perintah.add("--port=" + port);
        perintah.add("--user=" + user);
        perintah.add("--routines");
        perintah.add("--single-transaction");
        perintah.add("--result-file=" + tujuan.getAbsolutePath());
        perintah.add(db);
        ProcessBuilder pb = new ProcessBuilder(perintah);
        pb.environment().put("MYSQL_PWD", sandi);          // sandi lewat variabel lingkungan, tidak tampil di daftar proses
        pb.redirectErrorStream(true);
        Process proses;
        try {
            proses = pb.start();
        } catch (IOException e) {
            throw new IOException("Program mysqldump tidak ditemukan. Isi lokasinya pada menu Konfigurasi "
                    + "(contoh XAMPP: C:\\xampp\\mysql\\bin\\mysqldump.exe).", e);
        }
        String keluaran = new String(proses.getInputStream().readAllBytes());
        try {
            if (proses.waitFor() != 0) {
                throw new IOException("Cadangan gagal: " + keluaran.trim());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Cadangan dibatalkan.", e);
        }
        if (!tujuan.exists() || tujuan.length() == 0) {
            throw new IOException("Berkas cadangan kosong. " + keluaran.trim());
        }
        return tujuan.length();
    }
}
