package com.tapro.util;

import com.tapro.model.Pengguna;

/** Menyimpan pengguna yang sedang masuk selama aplikasi berjalan. */
public final class Session {

    private static Pengguna penggunaAktif;

    private Session() {
    }

    public static Pengguna getPengguna() {
        return penggunaAktif;
    }

    public static void masuk(Pengguna pengguna) {
        penggunaAktif = pengguna;
    }

    public static void keluar() {
        penggunaAktif = null;
    }
}
