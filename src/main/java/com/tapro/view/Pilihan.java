package com.tapro.view;

/** Item daftar pilihan (JComboBox): id data dan teks yang ditampilkan. id 0 dipakai untuk placeholder. */
public record Pilihan(int id, String teks) {

    @Override
    public String toString() {
        return teks;
    }
}
