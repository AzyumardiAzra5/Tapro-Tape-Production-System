package com.tapro.model;

import java.math.BigDecimal;

/** Model tabel bahan_baku. stokSaatIni berasal dari view v_stok_bahan (hanya dibaca). */
public class BahanBaku {

    private int idBahan;
    private String namaBahan;
    private String satuan;
    private BigDecimal stokMinimum = BigDecimal.ZERO;
    private BigDecimal stokSaatIni = BigDecimal.ZERO;

    public int getIdBahan() { return idBahan; }
    public void setIdBahan(int idBahan) { this.idBahan = idBahan; }
    public String getNamaBahan() { return namaBahan; }
    public void setNamaBahan(String namaBahan) { this.namaBahan = namaBahan; }
    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }
    public BigDecimal getStokMinimum() { return stokMinimum; }
    public void setStokMinimum(BigDecimal stokMinimum) { this.stokMinimum = stokMinimum; }
    public BigDecimal getStokSaatIni() { return stokSaatIni; }
    public void setStokSaatIni(BigDecimal stokSaatIni) { this.stokSaatIni = stokSaatIni; }
}
