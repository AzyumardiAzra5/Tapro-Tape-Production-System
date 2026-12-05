package com.tapro.dao;

import java.sql.Connection;
import java.sql.SQLException;

/** Pembantu transaksi basis data: rollback dan penutupan koneksi yang aman. */
final class Transaksi {

    private Transaksi() {
    }

    static Connection mulai() throws SQLException {
        Connection k = com.tapro.util.DBConnection.getConnection();
        k.setAutoCommit(false);
        return k;
    }

    static void batalkan(Connection k) {
        try {
            if (k != null) {
                k.rollback();
            }
        } catch (SQLException ignored) {
            // rollback gagal biasanya karena koneksi sudah terputus
        }
    }

    static void tutup(Connection k) {
        try {
            if (k != null) {
                k.setAutoCommit(true);
                k.close();
            }
        } catch (SQLException ignored) {
            // koneksi sudah tertutup
        }
    }
}
