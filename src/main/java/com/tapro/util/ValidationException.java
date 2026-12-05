package com.tapro.util;

import java.awt.Component;

/** Pelanggaran aturan validasi masukan. Membawa komponen yang perlu diberi fokus. */
public class ValidationException extends RuntimeException {

    private final transient Component fokus;

    public ValidationException(String pesan, Component fokus) {
        super(pesan);
        this.fokus = fokus;
    }

    public Component getFokus() {
        return fokus;
    }
}
