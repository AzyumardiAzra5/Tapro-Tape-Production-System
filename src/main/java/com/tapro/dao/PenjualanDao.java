package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.Penjualan;
import com.tapro.model.PenjualanDetail;
import com.tapro.util.DBConnection;
import com.tapro.util.Format;
import com.tapro.util.Session;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Akses data penjualan (master-detail). Penyimpanan dilakukan dalam satu transaksi basis data:
 * bila salah satu langkah gagal, seluruh perubahan dibatalkan (rollback).
 */
public class PenjualanDao {

    /**
     * Menyimpan header dan seluruh detail penjualan secara atomik.
     * Langkah: (1) periksa stok tiap produk, (2) buat nomor transaksi, (3) simpan header,
     * (4) simpan detail, (5) commit. Kegagalan pada langkah mana pun memicu rollback.
     */
    public Penjualan simpan(Penjualan p) {
        Otorisasi.wajib(Izin.PENJUALAN_CATAT);
        p.setIdPengguna(Otorisasi.idPengguna());                  // pencatat selalu pengguna yang sedang masuk
        if (p.getDetail().isEmpty()) {
            throw new DaoException("Transaksi harus memiliki minimal satu item.");
        }
        Connection k = null;
        try {
            k = DBConnection.getConnection();
            k.setAutoCommit(false);                                // mulai transaksi
            for (PenjualanDetail d : p.getDetail()) {
                periksaStok(k, d);                                 // juga mengunci harga sesuai data master
            }
            periksaPembayaran(p);
            p.setNoTransaksi(buatNomor(k, p.getTanggal()));
            p.setIdPenjualan(simpanHeader(k, p));
            simpanDetail(k, p);
            k.commit();                                            // semua langkah berhasil
            LogDao.catat("PENJUALAN_BARU", p.getNoTransaksi() + " | " + Format.rupiah(p.hitungTotalDetail()) + " | " + p.getStatus());
            return p;
        } catch (SQLException e) {
            batalkan(k);
            throw DaoException.dari(e, "menyimpan penjualan");
        } catch (RuntimeException e) {
            batalkan(k);                                           // termasuk DaoException dari pemeriksaan stok
            throw e;
        } finally {
            tutup(k);
        }
    }

    private void periksaStok(Connection k, PenjualanDetail d) throws SQLException {
        // Kunci baris produk agar dua transaksi tidak memakai stok yang sama secara bersamaan.
        try (PreparedStatement kunci = k.prepareStatement(
                "SELECT nama_produk, harga_jual, aktif FROM produk WHERE id_produk = ? FOR UPDATE")) {
            kunci.setInt(1, d.getIdProduk());
            try (ResultSet rs = kunci.executeQuery()) {
                if (!rs.next()) {
                    throw new DaoException("Produk dengan ID " + d.getIdProduk() + " tidak ditemukan.");
                }
                if (!rs.getBoolean("aktif")) {
                    throw new DaoException("Produk " + rs.getString("nama_produk") + " tidak aktif dan tidak dapat dijual.");
                }
                d.setHargaSatuan(rs.getBigDecimal("harga_jual"));   // harga selalu dari master, bukan dari klien
            }
        }
        if (d.getJumlah() == null || d.getJumlah().signum() <= 0) {
            throw new DaoException("Jumlah item harus lebih dari 0.");
        }
        try (PreparedStatement ps = k.prepareStatement(
                "SELECT nama_produk, stok_saat_ini FROM v_stok_produk WHERE id_produk = ?")) {
            ps.setInt(1, d.getIdProduk());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getBigDecimal("stok_saat_ini").compareTo(d.getJumlah()) < 0) {
                    throw new DaoException("Stok " + rs.getString("nama_produk") + " tidak mencukupi. Tersedia "
                            + Format.angka(rs.getBigDecimal("stok_saat_ini")) + ", diminta " + Format.angka(d.getJumlah()) + ".");
                }
            }
        }
    }

    /** Tunai pada transaksi selesai: uang diterima wajib dan tidak boleh kurang dari total. */
    private void periksaPembayaran(Penjualan p) {
        BigDecimal total = p.hitungTotalDetail();
        if ("tunai".equals(p.getMetodeBayar()) && "selesai".equals(p.getStatus())) {
            if (p.getJumlahBayar() == null) {
                throw new DaoException("Isi jumlah uang yang diterima untuk pembayaran tunai.");
            }
            if (p.getJumlahBayar().compareTo(total) < 0) {
                throw new DaoException("Uang yang diterima (" + Format.rupiah(p.getJumlahBayar())
                        + ") kurang dari total " + Format.rupiah(total) + ".");
            }
        }
        if (p.getJumlahBayar() != null && p.getJumlahBayar().signum() < 0) {
            throw new DaoException("Jumlah bayar tidak boleh negatif.");
        }
    }

    private String buatNomor(Connection k, LocalDate tanggal) throws SQLException {
        String awalan = "TRX-" + tanggal.format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        try (PreparedStatement ps = k.prepareStatement(
                "SELECT no_transaksi FROM penjualan WHERE no_transaksi LIKE ? ORDER BY no_transaksi DESC LIMIT 1")) {
            ps.setString(1, awalan + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int urut = rs.next() ? Integer.parseInt(rs.getString(1).substring(awalan.length())) + 1 : 1;
                return awalan + String.format("%03d", urut);
            }
        }
    }

    private int simpanHeader(Connection k, Penjualan p) throws SQLException {
        String sql = "INSERT INTO penjualan (no_transaksi, tanggal, nama_pembeli, metode_bayar, status, tanggal_ambil, id_pengguna, jumlah_bayar) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = k.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getNoTransaksi());
            ps.setDate(2, Date.valueOf(p.getTanggal()));
            ps.setString(3, p.getNamaPembeli());
            ps.setString(4, p.getMetodeBayar());
            ps.setString(5, p.getStatus());
            ps.setDate(6, p.getTanggalAmbil() == null ? null : Date.valueOf(p.getTanggalAmbil()));
            ps.setInt(7, p.getIdPengguna());
            ps.setBigDecimal(8, p.getJumlahBayar());
            ps.executeUpdate();
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                kunci.next();
                return kunci.getInt(1);
            }
        }
    }

    private void simpanDetail(Connection k, Penjualan p) throws SQLException {
        String sql = "INSERT INTO penjualan_detail (id_penjualan, id_produk, jumlah, harga_satuan) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = k.prepareStatement(sql)) {
            for (PenjualanDetail d : p.getDetail()) {
                ps.setInt(1, p.getIdPenjualan());
                ps.setInt(2, d.getIdProduk());
                ps.setBigDecimal(3, d.getJumlah());
                ps.setBigDecimal(4, d.getHargaSatuan());
                ps.executeUpdate();
            }
        }
    }

    /** Mencari riwayat penjualan berdasarkan nomor atau pembeli, dengan filter status (null = semua). */
    public List<Penjualan> cari(String kata, String status) {
        return cari(kata, status, null);
    }

    /**
     * Mencari riwayat penjualan. Bila {@code idPengguna} tidak null, hanya transaksi yang dicatat pengguna
     * tersebut yang dikembalikan (dipakai untuk petugas); null berarti semua transaksi (admin).
     */
    public List<Penjualan> cari(String kata, String status, Integer idPengguna) {
        Otorisasi.wajib(Izin.PENJUALAN_LIHAT);
        if (Session.getPengguna().isPetugas()) {
            idPengguna = Session.getPengguna().getIdPengguna();    // petugas hanya melihat transaksinya sendiri
        }
        String sql = "SELECT v.id_penjualan, v.no_transaksi, v.tanggal, v.nama_pembeli, v.metode_bayar, v.status, "
                + "v.total_penjualan, j.id_pengguna, u.nama_lengkap, j.jumlah_bayar "
                + "FROM v_total_penjualan v "
                + "JOIN penjualan j ON j.id_penjualan = v.id_penjualan "
                + "JOIN pengguna u ON u.id_pengguna = j.id_pengguna "
                + "WHERE (v.no_transaksi LIKE ? OR COALESCE(v.nama_pembeli, '') LIKE ?) "
                + "AND (? IS NULL OR v.status = ?) "
                + (idPengguna == null ? "" : "AND j.id_pengguna = ? ")
                + "ORDER BY v.tanggal DESC, v.no_transaksi DESC";
        List<Penjualan> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, status);
            ps.setString(4, status);
            if (idPengguna != null) {
                ps.setInt(5, idPengguna);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Penjualan p = new Penjualan();
                    p.setIdPenjualan(rs.getInt("id_penjualan"));
                    p.setNoTransaksi(rs.getString("no_transaksi"));
                    p.setTanggal(rs.getDate("tanggal").toLocalDate());
                    p.setNamaPembeli(rs.getString("nama_pembeli"));
                    p.setMetodeBayar(rs.getString("metode_bayar"));
                    p.setStatus(rs.getString("status"));
                    p.setTotal(rs.getBigDecimal("total_penjualan"));
                    p.setIdPengguna(rs.getInt("id_pengguna"));
                    p.setNamaPetugas(rs.getString("nama_lengkap"));
                    p.setJumlahBayar(rs.getBigDecimal("jumlah_bayar"));
                    hasil.add(p);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat riwayat penjualan");
        }
        return hasil;
    }

    /** Rincian item pada satu transaksi. */
    public List<PenjualanDetail> detailDari(int idPenjualan) {
        Otorisasi.wajib(Izin.PENJUALAN_LIHAT);
        periksaKepemilikan(idPenjualan);
        String sql = "SELECT d.id_detail, d.id_produk, p.nama_produk, d.jumlah, d.harga_satuan "
                + "FROM penjualan_detail d JOIN produk p ON p.id_produk = d.id_produk "
                + "WHERE d.id_penjualan = ? ORDER BY d.id_detail";
        List<PenjualanDetail> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, idPenjualan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PenjualanDetail d = new PenjualanDetail();
                    d.setIdDetail(rs.getInt("id_detail"));
                    d.setIdProduk(rs.getInt("id_produk"));
                    d.setNamaProduk(rs.getString("nama_produk"));
                    d.setJumlah(rs.getBigDecimal("jumlah"));
                    d.setHargaSatuan(rs.getBigDecimal("harga_satuan"));
                    hasil.add(d);
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat rincian penjualan");
        }
        return hasil;
    }

    /** Petugas hanya boleh membuka transaksi miliknya; Owner boleh semua. */
    private void periksaKepemilikan(int idPenjualan) {
        if (!Session.getPengguna().isPetugas()) {
            return;
        }
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement("SELECT id_pengguna FROM penjualan WHERE id_penjualan = ?")) {
            ps.setInt(1, idPenjualan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) != Session.getPengguna().getIdPengguna()) {
                    throw new com.tapro.auth.AksesDitolakException("Transaksi ini dicatat oleh petugas lain.");
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memeriksa transaksi");
        }
    }

    /**
     * Mengubah status transaksi. Aturan: dipesan boleh menjadi selesai atau batal,
     * selesai boleh menjadi batal, dan batal tidak dapat diubah lagi.
     */
    public void ubahStatus(int idPenjualan, String statusBaru) {
        Otorisasi.wajib(Izin.PENJUALAN_UBAH_STATUS);
        Connection k = null;
        String nomor = null;
        try {
            k = DBConnection.getConnection();
            k.setAutoCommit(false);
            String lama;
            try (PreparedStatement ps = k.prepareStatement(
                    "SELECT status, id_pengguna, no_transaksi FROM penjualan WHERE id_penjualan = ? FOR UPDATE")) {
                ps.setInt(1, idPenjualan);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DaoException("Transaksi tidak ditemukan.");
                    }
                    lama = rs.getString(1);
                    nomor = rs.getString(3);
                    if (rs.getInt(2) != Otorisasi.idPengguna()) {
                        throw new com.tapro.auth.AksesDitolakException("Transaksi ini dicatat oleh petugas lain.");
                    }
                }
            }
            boolean boleh = ("dipesan".equals(lama) && ("selesai".equals(statusBaru) || "batal".equals(statusBaru)))
                    || ("selesai".equals(lama) && "batal".equals(statusBaru));
            if (!boleh) {
                throw new DaoException("Status " + lama + " tidak dapat diubah menjadi " + statusBaru + ".");
            }
            try (PreparedStatement ps = k.prepareStatement("UPDATE penjualan SET status = ? WHERE id_penjualan = ?")) {
                ps.setString(1, statusBaru);
                ps.setInt(2, idPenjualan);
                ps.executeUpdate();
            }
            k.commit();
            LogDao.catat("PENJUALAN_STATUS", nomor + " : " + lama + " -> " + statusBaru);
        } catch (SQLException e) {
            batalkan(k);
            throw DaoException.dari(e, "mengubah status penjualan");
        } catch (RuntimeException e) {
            batalkan(k);
            throw e;
        } finally {
            tutup(k);
        }
    }

    private void batalkan(Connection k) {
        try {
            if (k != null) {
                k.rollback();
            }
        } catch (SQLException ignored) {
            // rollback gagal biasanya karena koneksi sudah terputus; tidak ada yang dapat dilakukan lagi
        }
    }

    private void tutup(Connection k) {
        try {
            if (k != null) {
                k.setAutoCommit(true);
                k.close();
            }
        } catch (SQLException ignored) {
            // koneksi sudah tertutup
        }
    }

    /** Dipakai pengujian: total transaksi dihitung dari detail (BigDecimal). */
    public BigDecimal totalDari(int idPenjualan) {
        BigDecimal total = BigDecimal.ZERO;
        for (PenjualanDetail d : detailDari(idPenjualan)) {
            total = total.add(d.getSubtotal());
        }
        return total;
    }

    /** Data struk satu transaksi (petugas hanya miliknya sendiri; Owner semua). Dicetak lewat templat "struk". */
    public com.tapro.model.DataLaporan dataStruk(int idPenjualan) {
        Otorisasi.wajib(Izin.PENJUALAN_LIHAT);
        Penjualan p = null;
        for (Penjualan x : cari("", null, null)) {             // cari() sudah menerapkan batas kepemilikan
            if (x.getIdPenjualan() == idPenjualan) {
                p = x;
            }
        }
        if (p == null) {
            throw new DaoException("Transaksi tidak ditemukan atau bukan milik Anda.");
        }
        java.util.List<java.util.Map<String, ?>> baris = new ArrayList<>();
        java.math.BigDecimal totalQty = java.math.BigDecimal.ZERO;
        for (PenjualanDetail d : detailDari(idPenjualan)) {
            totalQty = totalQty.add(d.getJumlah());
            java.util.Map<String, Object> b = new java.util.HashMap<>();
            b.put("produk", d.getNamaProduk());
            b.put("rincian", Format.angka(d.getJumlah()) + " x " + Format.rupiah(d.getHargaSatuan()));
            b.put("subtotal", Format.rupiah(d.getJumlah().multiply(d.getHargaSatuan())));
            baris.add(b);
        }
        java.util.Map<String, Object> param = LaporanDao.parameterUmum();
        param.put("NO_TRANSAKSI", p.getNoTransaksi());
        param.put("TANGGAL", Format.tanggal(p.getTanggal()));
        param.put("JAM", java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));
        param.put("TOTAL_QTY", Format.angka(totalQty));
        param.put("KASIR", p.getNamaPetugas());
        param.put("PEMBELI", p.getNamaPembeli() == null || p.getNamaPembeli().isBlank() ? "-" : p.getNamaPembeli());
        param.put("METODE", p.getMetodeBayar());
        param.put("STATUS", p.getStatus());
        param.put("TOTAL", Format.rupiah(p.getTotal()));
        boolean tunai = p.getJumlahBayar() != null && "tunai".equals(p.getMetodeBayar());
        param.put("LABEL_BAYAR", "tunai".equals(p.getMetodeBayar()) ? "Bayar (Tunai)" : "Bayar (Transfer)");
        param.put("BAYAR", p.getJumlahBayar() == null ? "-" : Format.rupiah(p.getJumlahBayar()));
        param.put("KEMBALI", tunai ? Format.rupiah(p.getJumlahBayar().subtract(p.getTotal())) : "-");
        return new com.tapro.model.DataLaporan("struk", "Struk " + p.getNoTransaksi(), param, baris);
    }
}
