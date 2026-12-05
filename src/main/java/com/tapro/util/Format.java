package com.tapro.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;

/** Format tampilan angka, rupiah, dan tanggal. */
public final class Format {

    private static final DecimalFormatSymbols SIMBOL = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));

    private Format() {
    }

    public static String angka(BigDecimal nilai) {
        return nilai == null ? "" : new DecimalFormat("#,##0.##", SIMBOL).format(nilai);
    }

    public static String rupiah(BigDecimal nilai) {
        return "Rp " + (nilai == null ? "0" : angka(nilai));
    }

    public static String tanggal(LocalDate tanggal) {
        return tanggal == null ? "" : tanggal.format(Validator.FORMAT_TANGGAL);
    }
}
