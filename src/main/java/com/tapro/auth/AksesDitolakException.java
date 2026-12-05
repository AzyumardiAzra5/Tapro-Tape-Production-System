package com.tapro.auth;

import com.tapro.dao.DaoException;

/** Dilempar saat pengguna mencoba proses yang tidak diizinkan perannya. Turunan DaoException agar pesannya tampil seperti galat data. */
public class AksesDitolakException extends DaoException {

    public AksesDitolakException(String pesan) {
        super(pesan);
    }
}
