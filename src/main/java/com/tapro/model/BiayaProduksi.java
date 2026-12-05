package com.tapro.model;

import java.math.BigDecimal;

/** Biaya non-bahan pada satu produksi (tabel biaya_produksi): gas, tenaga kerja, dan sebagainya. */
public record BiayaProduksi(String jenis, BigDecimal jumlah, String keterangan) {
}
