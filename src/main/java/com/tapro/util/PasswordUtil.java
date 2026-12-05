package com.tapro.util;

import org.mindrot.jbcrypt.BCrypt;

/** Pembungkus hash kata sandi BCrypt. Kata sandi tidak pernah disimpan sebagai teks biasa. */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    public static String hash(String sandiTeks) {
        return BCrypt.hashpw(sandiTeks, BCrypt.gensalt(10));
    }

    public static boolean verifikasi(String sandiTeks, String hashTersimpan) {
        try {
            return BCrypt.checkpw(sandiTeks, hashTersimpan);
        } catch (IllegalArgumentException e) {
            return false; // format hash tidak valid
        }
    }
}
