package com.tapro.model;

import java.math.BigDecimal;

/** Model baris detail penjualan (tabel penjualan_detail). */
public class PenjualanDetail {

    private int idDetail;
    private int idProduk;
    private String namaProduk;
    private BigDecimal jumlah = BigDecimal.ZERO;
    private BigDecimal hargaSatuan = BigDecimal.ZERO;

    public int getIdDetail() { return idDetail; }
    public void setIdDetail(int idDetail) { this.idDetail = idDetail; }
    public int getIdProduk() { return idProduk; }
    public void setIdProduk(int idProduk) { this.idProduk = idProduk; }
    public String getNamaProduk() { return namaProduk; }
    public void setNamaProduk(String namaProduk) { this.namaProduk = namaProduk; }
    public BigDecimal getJumlah() { return jumlah; }
    public void setJumlah(BigDecimal jumlah) { this.jumlah = jumlah; }
    public BigDecimal getHargaSatuan() { return hargaSatuan; }
    public void setHargaSatuan(BigDecimal hargaSatuan) { this.hargaSatuan = hargaSatuan; }

    /** Subtotal dihitung dari jumlah x harga (tidak disimpan ganda; di basis data berupa kolom turunan). */
    public BigDecimal getSubtotal() {
        return jumlah.multiply(hargaSatuan);
    }
}
