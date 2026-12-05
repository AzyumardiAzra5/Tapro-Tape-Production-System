package com.tapro.auth;

import com.tapro.model.Pengguna;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Daftar hak akses aplikasi dan peran yang memilikinya. Inilah satu-satunya tempat aturan peran
 * didefinisikan; menu hanya mengikuti aturan ini, dan DAO memeriksanya lagi saat data diproses.
 *
 * <pre>
 *  Owner   : memantau (dashboard, laporan, riwayat penjualan, stok, pembelian, produksi); tidak mencatat transaksi.
 *  Admin IT: akun dan peran, konfigurasi, audit login, cadangan database, data master; TIDAK menyentuh transaksi bisnis.
 *  Petugas : penjualan dan operasional harian (pembelian bahan, produksi, produk rusak), stok.
 * </pre>
 */
public enum Izin {
    // --- administrasi sistem
    PENGGUNA_KELOLA(Pengguna.ADMIN),
    AUDIT_LIHAT(Pengguna.ADMIN),
    KONFIGURASI_UBAH(Pengguna.ADMIN),
    DATABASE_KELOLA(Pengguna.ADMIN),
    MASTER_UBAH(Pengguna.ADMIN),
    // --- data master (baca)
    MASTER_LIHAT(Pengguna.ADMIN, Pengguna.PETUGAS, Pengguna.OWNER),
    // --- transaksi bisnis (hanya petugas yang mencatat)
    PENJUALAN_CATAT(Pengguna.PETUGAS),
    PENJUALAN_UBAH_STATUS(Pengguna.PETUGAS),
    PEMBELIAN_CATAT(Pengguna.PETUGAS),
    PRODUKSI_CATAT(Pengguna.PETUGAS),
    RUSAK_CATAT(Pengguna.PETUGAS),
    // --- pemantauan
    PENJUALAN_LIHAT(Pengguna.PETUGAS, Pengguna.OWNER),
    TRANSAKSI_LIHAT(Pengguna.PETUGAS, Pengguna.OWNER),
    STOK_LIHAT(Pengguna.PETUGAS, Pengguna.OWNER),
    LAPORAN_LIHAT(Pengguna.OWNER),
    // --- delapan laporan JasperReports (menu Laporan; isi menu mengikuti izin ini)
    LAPORAN_MASTER_PRODUK(Pengguna.OWNER, Pengguna.ADMIN),               // 1
    LAPORAN_PENJUALAN(Pengguna.OWNER, Pengguna.PETUGAS),                 // 2 (petugas: hanya transaksinya sendiri)
    LAPORAN_REKAP_PENJUALAN(Pengguna.OWNER),                             // 3
    LAPORAN_STOK_BAHAN(Pengguna.OWNER, Pengguna.ADMIN, Pengguna.PETUGAS), // 4
    LAPORAN_PEMBELIAN(Pengguna.OWNER),                                   // 5
    LAPORAN_PRODUKSI(Pengguna.OWNER),                                    // 6
    LAPORAN_KINERJA(Pengguna.OWNER),                                     // 7
    LAPORAN_PENJUALAN_HARIAN(Pengguna.OWNER),                            // 8
    DASHBOARD_OWNER(Pengguna.OWNER),
    DASHBOARD_ADMIN(Pengguna.ADMIN),
    DASHBOARD_PETUGAS(Pengguna.PETUGAS);

    private final Set<String> peran = new HashSet<>();

    Izin(String... daftar) {
        peran.addAll(Arrays.asList(daftar));
    }

    public boolean dimiliki(Pengguna p) {
        return p != null && p.isAktif() && peran.contains(p.getPeran());
    }
}
