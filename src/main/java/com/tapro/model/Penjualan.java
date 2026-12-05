package com.tapro.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Model header penjualan (tabel penjualan) beserta daftar detailnya. */
public class Penjualan {

    private int idPenjualan;
    private String noTransaksi;
    private LocalDate tanggal;
    private String namaPembeli;
    private String metodeBayar = "tunai";
    private String status = "selesai";
    private LocalDate tanggalAmbil;
    private BigDecimal jumlahBayar;                  // uang yang diterima (wajib untuk tunai selesai); null bila belum ada
    private int idPengguna;
    private String namaPetugas;                      // nama pengguna yang mencatat (untuk daftar riwayat)
    private BigDecimal total = BigDecimal.ZERO;   // hasil view v_total_penjualan (untuk daftar riwayat)
    private final List<PenjualanDetail> detail = new ArrayList<>();

    public int getIdPenjualan() { return idPenjualan; }
    public void setIdPenjualan(int idPenjualan) { this.idPenjualan = idPenjualan; }
    public String getNoTransaksi() { return noTransaksi; }
    public void setNoTransaksi(String noTransaksi) { this.noTransaksi = noTransaksi; }
    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }
    public String getNamaPembeli() { return namaPembeli; }
    public void setNamaPembeli(String namaPembeli) { this.namaPembeli = namaPembeli; }
    public String getMetodeBayar() { return metodeBayar; }
    public void setMetodeBayar(String metodeBayar) { this.metodeBayar = metodeBayar; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getTanggalAmbil() { return tanggalAmbil; }
    public void setTanggalAmbil(LocalDate tanggalAmbil) { this.tanggalAmbil = tanggalAmbil; }
    public BigDecimal getJumlahBayar() { return jumlahBayar; }
    public void setJumlahBayar(BigDecimal jumlahBayar) { this.jumlahBayar = jumlahBayar; }
    public int getIdPengguna() { return idPengguna; }
    public String getNamaPetugas() { return namaPetugas; }
    public void setNamaPetugas(String namaPetugas) { this.namaPetugas = namaPetugas; }
    public void setIdPengguna(int idPengguna) { this.idPengguna = idPengguna; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public List<PenjualanDetail> getDetail() { return detail; }

    /** Total dari seluruh detail yang sedang diisi pada form. */
    public BigDecimal hitungTotalDetail() {
        BigDecimal jumlah = BigDecimal.ZERO;
        for (PenjualanDetail d : detail) {
            jumlah = jumlah.add(d.getSubtotal());
        }
        return jumlah;
    }
}
