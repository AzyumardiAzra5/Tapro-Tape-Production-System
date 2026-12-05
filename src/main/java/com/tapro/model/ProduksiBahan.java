package com.tapro.model;

import java.math.BigDecimal;

/** Bahan yang dipakai pada satu produksi (tabel produksi_bahan). Harga saat dipakai disimpan sebagai riwayat. */
public record ProduksiBahan(int idBahan, String namaBahan, String satuan, BigDecimal jumlahDipakai, BigDecimal hargaSatuan) {

    public BigDecimal subtotal() {
        return hargaSatuan == null ? BigDecimal.ZERO : jumlahDipakai.multiply(hargaSatuan);
    }
}
