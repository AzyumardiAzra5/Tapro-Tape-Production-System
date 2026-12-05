package com.tapro.model;

import java.math.BigDecimal;

/** Model tabel produk. stokSaatIni berasal dari view v_stok_produk (hanya dibaca). */
public class Produk {

    private int idProduk;
    private String namaProduk;
    private String satuan;
    private BigDecimal hargaJual = BigDecimal.ZERO;
    private boolean aktif = true;
    private BigDecimal stokSaatIni = BigDecimal.ZERO;

    public int getIdProduk() { return idProduk; }
    public void setIdProduk(int idProduk) { this.idProduk = idProduk; }
    public String getNamaProduk() { return namaProduk; }
    public void setNamaProduk(String namaProduk) { this.namaProduk = namaProduk; }
    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }
    public BigDecimal getHargaJual() { return hargaJual; }
    public void setHargaJual(BigDecimal hargaJual) { this.hargaJual = hargaJual; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    public BigDecimal getStokSaatIni() { return stokSaatIni; }
    public void setStokSaatIni(BigDecimal stokSaatIni) { this.stokSaatIni = stokSaatIni; }

    /** Teks yang tampil pada daftar pilihan (JComboBox). */
    @Override
    public String toString() {
        return namaProduk;
    }
}
