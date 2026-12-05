package com.tapro.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Pembelian bahan baku (tabel pembelian_bahan). Nama-nama berasal dari join dan hanya untuk tampilan. */
public record PembelianBahan(int id, LocalDate tanggal, int idBahan, String namaBahan, String satuan,
                             int idPemasok, String namaPemasok, BigDecimal jumlah, BigDecimal hargaSatuan,
                             String namaPetugas, String keterangan) {

    public BigDecimal total() {
        return jumlah.multiply(hargaSatuan);
    }
}
