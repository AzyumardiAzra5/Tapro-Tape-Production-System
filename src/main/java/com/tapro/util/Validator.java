package com.tapro.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import javax.swing.JComboBox;
import javax.swing.text.JTextComponent;

/**
 * Kumpulan aturan validasi masukan. Setiap method mengembalikan nilai yang sudah bersih
 * atau melempar {@link ValidationException} berisi pesan dalam bahasa Indonesia.
 */
public final class Validator {

    public static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Validator() {
    }

    /** Aturan 1: kolom wajib diisi. */
    public static String wajib(JTextComponent komponen, String label) {
        String nilai = komponen.getText().trim();
        if (nilai.isEmpty()) {
            throw new ValidationException(label + " wajib diisi.", komponen);
        }
        return nilai;
    }

    /** Aturan 2: panjang teks tidak boleh melebihi batas kolom basis data. */
    public static String wajibMaks(JTextComponent komponen, String label, int maks) {
        String nilai = wajib(komponen, label);
        if (nilai.length() > maks) {
            throw new ValidationException(label + " maksimal " + maks + " karakter.", komponen);
        }
        return nilai;
    }

    /** Teks opsional: boleh kosong, tetapi tidak boleh melebihi batas panjang. */
    public static String opsionalMaks(JTextComponent komponen, String label, int maks) {
        String nilai = komponen.getText().trim();
        if (nilai.length() > maks) {
            throw new ValidationException(label + " maksimal " + maks + " karakter.", komponen);
        }
        return nilai.isEmpty() ? null : nilai;
    }

    /** Aturan 3: nilai harus cocok dengan pola tertentu. */
    public static String pola(String nilai, String regex, String pesan, JTextComponent komponen) {
        if (!nilai.matches(regex)) {
            throw new ValidationException(pesan, komponen);
        }
        return nilai;
    }

    /** Aturan 4: angka lebih dari nol (maksimal 2 desimal, tanpa pemisah ribuan). */
    public static BigDecimal angkaPositif(JTextComponent komponen, String label) {
        BigDecimal angka = angka(komponen, label);
        if (angka.signum() <= 0) {
            throw new ValidationException(label + " harus lebih dari 0.", komponen);
        }
        return angka;
    }

    /** Angka nol atau lebih (misalnya harga dan stok minimum). */
    public static BigDecimal angkaNolAtauLebih(JTextComponent komponen, String label) {
        return angka(komponen, label);
    }

    private static BigDecimal angka(JTextComponent komponen, String label) {
        String teks = wajib(komponen, label).replace(',', '.');
        if (!teks.matches("\\d{1,10}(\\.\\d{1,2})?")) {
            throw new ValidationException(label
                    + " harus berupa angka (contoh: 15000 atau 2.5), tanpa pemisah ribuan.", komponen);
        }
        return new BigDecimal(teks);
    }

    /** Aturan 5: tanggal berformat dd-MM-yyyy dan benar-benar ada di kalender. */
    public static LocalDate tanggal(JTextComponent komponen, String label) {
        String teks = wajib(komponen, label);
        try {
            return LocalDate.parse(teks, FORMAT_TANGGAL);
        } catch (DateTimeParseException e) {
            throw new ValidationException(label + " harus berformat dd-MM-yyyy dan berupa tanggal yang valid.", komponen);
        }
    }

    /** Aturan 6: pilihan pada daftar harus dipilih (indeks 0 dianggap placeholder). */
    public static void pilih(JComboBox<?> komponen, String pesan) {
        if (komponen.getSelectedIndex() <= 0) {
            throw new ValidationException(pesan, komponen);
        }
    }
}
