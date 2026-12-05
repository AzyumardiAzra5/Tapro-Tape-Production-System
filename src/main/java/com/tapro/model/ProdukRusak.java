package com.tapro.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Produk gagal/rusak (tabel produk_rusak) yang mengurangi stok produk jadi. */
public record ProdukRusak(int id, LocalDate tanggal, int idProduk, String namaProduk, String satuan,
                          Integer idProduksi, String kodeProduksi, BigDecimal jumlah, String penyebab, String namaPetugas) {
}
