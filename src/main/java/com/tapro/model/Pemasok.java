package com.tapro.model;

/** Model tabel pemasok. */
public class Pemasok {

    private int idPemasok;
    private String namaPemasok;
    private String noTelp;
    private String alamat;

    public int getIdPemasok() { return idPemasok; }
    public void setIdPemasok(int idPemasok) { this.idPemasok = idPemasok; }
    public String getNamaPemasok() { return namaPemasok; }
    public void setNamaPemasok(String namaPemasok) { this.namaPemasok = namaPemasok; }
    public String getNoTelp() { return noTelp; }
    public void setNoTelp(String noTelp) { this.noTelp = noTelp; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
}
