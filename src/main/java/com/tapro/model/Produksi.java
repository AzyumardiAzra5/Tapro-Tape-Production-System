package com.tapro.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Header produksi (tabel produksi) beserta biaya dari view v_biaya_produksi. */
public record Produksi(int id, String kode, LocalDate tanggal, int idProduk, String namaProduk, String satuan,
                       BigDecimal jumlahHasil, String namaPetugas, String catatan,
                       BigDecimal biayaBahan, BigDecimal biayaLain) {

    public BigDecimal totalBiaya() {
        return biayaBahan.add(biayaLain);
    }

    /** Biaya produksi per satuan hasil (HPP). */
    public BigDecimal biayaPerUnit() {
        return jumlahHasil.signum() == 0 ? BigDecimal.ZERO : totalBiaya().divide(jumlahHasil, 2, RoundingMode.HALF_UP);
    }
}
