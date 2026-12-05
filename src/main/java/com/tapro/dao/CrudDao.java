package com.tapro.dao;

import java.util.List;

/** Kontrak operasi dasar untuk modul data master. */
public interface CrudDao<T> {

    /** Mencari data; kata kosong berarti semua data, filter null berarti tanpa penyaringan. */
    List<T> cari(String kata, String filter);

    void tambah(T data);

    void ubah(T data);

    void hapus(int id);
}
