package com.tapro.dao;

import java.sql.SQLException;

/**
 * Kesalahan akses data. Membungkus SQLException menjadi pesan yang mudah dipahami pengguna,
 * sehingga lapisan View tidak perlu mengenal SQL.
 */
public class DaoException extends RuntimeException {

    public DaoException(String pesan) {
        super(pesan);
    }

    public DaoException(String pesan, Throwable penyebab) {
        super(pesan, penyebab);
    }

    /** Menerjemahkan kode kesalahan MySQL/MariaDB ke pesan berbahasa Indonesia. */
    public static DaoException dari(SQLException e, String aksi) {
        switch (e.getErrorCode()) {
            case 1062:
                return new DaoException("Data gagal disimpan karena nilainya sudah ada (harus unik).", e);
            case 1451:
                return new DaoException("Data tidak dapat dihapus karena masih dipakai pada data lain.", e);
            case 1452:
                return new DaoException("Data rujukan tidak ditemukan sehingga data gagal disimpan.", e);
            case 4025:
            case 3819:
                return new DaoException("Data melanggar batasan nilai (misalnya jumlah harus lebih dari 0).", e);
            default:
                break;
        }
        String sqlState = e.getSQLState() == null ? "" : e.getSQLState();
        if (sqlState.startsWith("08") || e.getMessage() != null && e.getMessage().contains("Communications link")) {
            return new DaoException("Tidak dapat terhubung ke basis data. Periksa MySQL dan berkas config.properties.", e);
        }
        return new DaoException("Gagal " + aksi + ": " + e.getMessage(), e);
    }
}
