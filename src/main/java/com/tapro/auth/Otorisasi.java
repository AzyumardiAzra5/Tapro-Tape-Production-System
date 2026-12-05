package com.tapro.auth;

import com.tapro.model.Pengguna;
import com.tapro.util.Session;

/** Pemeriksaan hak akses pada proses sistem (bukan sekadar menyembunyikan menu). */
public final class Otorisasi {

    private Otorisasi() {
    }

    public static boolean boleh(Izin izin) {
        return izin.dimiliki(Session.getPengguna());
    }

    /** Melempar {@link AksesDitolakException} bila pengguna saat ini tidak memiliki izin. */
    public static void wajib(Izin izin) {
        Pengguna p = Session.getPengguna();
        if (p == null) {
            throw new AksesDitolakException("Sesi tidak ditemukan. Silakan masuk kembali.");
        }
        if (!izin.dimiliki(p)) {
            throw new AksesDitolakException("Peran " + p.getNamaPeran() + " tidak memiliki hak untuk proses ini.");
        }
    }

    /** Id pengguna yang sedang masuk; gagal bila tidak ada sesi. */
    public static int idPengguna() {
        Pengguna p = Session.getPengguna();
        if (p == null) {
            throw new AksesDitolakException("Sesi tidak ditemukan. Silakan masuk kembali.");
        }
        return p.getIdPengguna();
    }
}
