package com.tapro.model;

/** Model tabel pengguna. */
public class Pengguna {

    public static final String OWNER = "owner";
    public static final String ADMIN = "admin";      // Admin IT
    public static final String PETUGAS = "petugas";  // Petugas/Kasir

    private int idPengguna;
    private String namaLengkap;
    private String username;
    private String passwordHash;
    private String passwordBaru;   // kata sandi teks biasa dari form; tidak pernah disimpan, hanya di-hash
    private String peran;          // "owner", "admin" (Admin IT), atau "petugas" (Petugas/Kasir)
    private boolean aktif = true;

    public int getIdPengguna() { return idPengguna; }
    public void setIdPengguna(int idPengguna) { this.idPengguna = idPengguna; }
    public String getNamaLengkap() { return namaLengkap; }
    public void setNamaLengkap(String namaLengkap) { this.namaLengkap = namaLengkap; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getPasswordBaru() { return passwordBaru; }
    public void setPasswordBaru(String passwordBaru) { this.passwordBaru = passwordBaru; }
    public String getPeran() { return peran; }
    public void setPeran(String peran) { this.peran = peran; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    public boolean isOwner() {
        return OWNER.equals(peran);
    }

    /** Admin IT. */
    public boolean isAdmin() {
        return ADMIN.equals(peran);
    }

    public boolean isPetugas() {
        return PETUGAS.equals(peran);
    }

    /** Nama peran untuk ditampilkan. */
    public String getNamaPeran() {
        return namaPeran(peran);
    }

    public static String namaPeran(String peran) {
        if (OWNER.equals(peran)) {
            return "Owner";
        }
        if (ADMIN.equals(peran)) {
            return "Admin IT";
        }
        return PETUGAS.equals(peran) ? "Petugas/Kasir" : String.valueOf(peran);
    }
}
