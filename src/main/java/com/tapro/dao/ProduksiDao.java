package com.tapro.dao;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.model.BiayaProduksi;
import com.tapro.model.Produksi;
import com.tapro.model.ProduksiBahan;
import com.tapro.util.DBConnection;
import com.tapro.util.Format;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Produksi: satu batch memakai beberapa bahan (mengurangi stok bahan), mencatat biaya lain, dan
 * menghasilkan satu produk (menambah stok produk). Semua langkah dalam satu transaksi basis data.
 */
public class ProduksiDao {

    /** Harga rata-rata tertimbang pembelian suatu bahan; 0 bila belum pernah dibeli. */
    public BigDecimal hargaRataRata(int idBahan) {
        Otorisasi.wajib(Izin.TRANSAKSI_LIHAT);
        try (Connection k = DBConnection.getConnection()) {
            return hargaRataRata(k, idBahan);
        } catch (SQLException e) {
            throw DaoException.dari(e, "menghitung harga bahan");
        }
    }

    private BigDecimal hargaRataRata(Connection k, int idBahan) throws SQLException {
        String sql = "SELECT COALESCE(SUM(jumlah * harga_satuan) / NULLIF(SUM(jumlah), 0), 0) FROM pembelian_bahan WHERE id_bahan = ?";
        try (PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, idBahan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1).setScale(2, RoundingMode.HALF_UP);
            }
        }
    }

    /**
     * Menyimpan produksi beserta bahan dan biayanya. Stok tiap bahan diperiksa dan dikunci; bahan dihargai
     * dengan harga rata-rata pembelian. Mengembalikan kode produksi (PRD-nnn).
     */
    public String simpan(LocalDate tanggal, int idProduk, BigDecimal jumlahHasil, String catatan,
                         List<ProduksiBahan> bahan, List<BiayaProduksi> biaya) {
        Otorisasi.wajib(Izin.PRODUKSI_CATAT);
        if (tanggal == null) {
            throw new DaoException("Tanggal produksi wajib diisi.");
        }
        if (jumlahHasil == null || jumlahHasil.signum() <= 0) {
            throw new DaoException("Jumlah hasil produksi harus lebih dari 0.");
        }
        if (bahan == null || bahan.isEmpty()) {
            throw new DaoException("Produksi harus memakai minimal satu bahan baku.");
        }
        Set<Integer> dipakai = new HashSet<>();
        for (ProduksiBahan b : bahan) {
            if (b.jumlahDipakai() == null || b.jumlahDipakai().signum() <= 0) {
                throw new DaoException("Jumlah bahan yang dipakai harus lebih dari 0.");
            }
            if (!dipakai.add(b.idBahan())) {
                throw new DaoException("Satu bahan tidak boleh dimasukkan dua kali pada produksi yang sama.");
            }
        }
        for (BiayaProduksi b : biaya) {
            if (b.jumlah() == null || b.jumlah().signum() < 0 || b.jenis() == null || b.jenis().isBlank()) {
                throw new DaoException("Biaya lain harus memiliki jenis dan jumlah yang valid.");
            }
        }
        Connection k = null;
        String kode;
        String namaProduk;
        try {
            k = Transaksi.mulai();
            try (PreparedStatement ps = k.prepareStatement("SELECT nama_produk FROM produk WHERE id_produk = ? FOR UPDATE")) {
                ps.setInt(1, idProduk);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DaoException("Produk tidak ditemukan.");
                    }
                    namaProduk = rs.getString(1);
                }
            }
            List<BigDecimal> harga = new ArrayList<>();
            for (ProduksiBahan b : bahan) {
                periksaStokBahan(k, b);
                harga.add(hargaRataRata(k, b.idBahan()));
            }
            kode = buatKode(k);
            int idProduksi;
            String sqlH = "INSERT INTO produksi (kode_produksi, tanggal, id_produk, jumlah_hasil, id_pengguna, catatan) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = k.prepareStatement(sqlH, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, kode);
                ps.setDate(2, Date.valueOf(tanggal));
                ps.setInt(3, idProduk);
                ps.setBigDecimal(4, jumlahHasil);
                ps.setInt(5, Otorisasi.idPengguna());
                ps.setString(6, catatan == null || catatan.isBlank() ? null : catatan);
                ps.executeUpdate();
                try (ResultSet g = ps.getGeneratedKeys()) {
                    g.next();
                    idProduksi = g.getInt(1);
                }
            }
            try (PreparedStatement ps = k.prepareStatement(
                    "INSERT INTO produksi_bahan (id_produksi, id_bahan, jumlah_dipakai, harga_satuan) VALUES (?, ?, ?, ?)")) {
                for (int i = 0; i < bahan.size(); i++) {
                    ps.setInt(1, idProduksi);
                    ps.setInt(2, bahan.get(i).idBahan());
                    ps.setBigDecimal(3, bahan.get(i).jumlahDipakai());
                    ps.setBigDecimal(4, harga.get(i));
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = k.prepareStatement(
                    "INSERT INTO biaya_produksi (id_produksi, jenis_biaya, jumlah_biaya, keterangan) VALUES (?, ?, ?, ?)")) {
                for (BiayaProduksi b : biaya) {
                    ps.setInt(1, idProduksi);
                    ps.setString(2, b.jenis().trim());
                    ps.setBigDecimal(3, b.jumlah());
                    ps.setString(4, b.keterangan() == null || b.keterangan().isBlank() ? null : b.keterangan());
                    ps.executeUpdate();
                }
            }
            k.commit();
        } catch (SQLException e) {
            Transaksi.batalkan(k);
            throw DaoException.dari(e, "menyimpan produksi");
        } catch (RuntimeException e) {
            Transaksi.batalkan(k);
            throw e;
        } finally {
            Transaksi.tutup(k);
        }
        LogDao.catat("PRODUKSI", kode + " | " + namaProduk + " x " + Format.angka(jumlahHasil));
        return kode;
    }

    private void periksaStokBahan(Connection k, ProduksiBahan b) throws SQLException {
        try (PreparedStatement kunci = k.prepareStatement("SELECT 1 FROM bahan_baku WHERE id_bahan = ? FOR UPDATE")) {
            kunci.setInt(1, b.idBahan());
            try (ResultSet rs = kunci.executeQuery()) {
                if (!rs.next()) {
                    throw new DaoException("Bahan baku dengan ID " + b.idBahan() + " tidak ditemukan.");
                }
            }
        }
        try (PreparedStatement ps = k.prepareStatement(
                "SELECT nama_bahan, satuan, stok_saat_ini FROM v_stok_bahan WHERE id_bahan = ?")) {
            ps.setInt(1, b.idBahan());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getBigDecimal(3).compareTo(b.jumlahDipakai()) < 0) {
                    throw new DaoException("Stok bahan " + rs.getString(1) + " tidak mencukupi. Tersedia "
                            + Format.angka(rs.getBigDecimal(3)) + " " + rs.getString(2) + ", dibutuhkan "
                            + Format.angka(b.jumlahDipakai()) + ".");
                }
            }
        }
    }

    private String buatKode(Connection k) throws SQLException {
        try (PreparedStatement ps = k.prepareStatement(
                "SELECT COALESCE(MAX(CAST(SUBSTRING(kode_produksi, 5) AS UNSIGNED)), 0) FROM produksi WHERE kode_produksi LIKE 'PRD-%'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("PRD-%03d", rs.getInt(1) + 1);
        }
    }

    /** Daftar produksi dengan biaya; kata mencari pada kode atau nama produk. */
    public List<Produksi> cari(String kata, LocalDate dari, LocalDate sampai) {
        Otorisasi.wajib(Izin.TRANSAKSI_LIHAT);
        String sql = "SELECT v.id_produksi, v.kode_produksi, v.tanggal, v.id_produk, pr.nama_produk, pr.satuan, v.jumlah_hasil, "
                + "u.nama_lengkap, p.catatan, v.biaya_bahan, v.biaya_lain "
                + "FROM v_biaya_produksi v JOIN produksi p ON p.id_produksi = v.id_produksi "
                + "JOIN produk pr ON pr.id_produk = v.id_produk JOIN pengguna u ON u.id_pengguna = p.id_pengguna "
                + "WHERE (v.kode_produksi LIKE ? OR pr.nama_produk LIKE ?) "
                + "AND (? IS NULL OR v.tanggal >= ?) AND (? IS NULL OR v.tanggal <= ?) "
                + "ORDER BY v.tanggal DESC, v.id_produksi DESC";
        List<Produksi> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            Date d1 = dari == null ? null : Date.valueOf(dari);
            Date d2 = sampai == null ? null : Date.valueOf(sampai);
            ps.setDate(3, d1);
            ps.setDate(4, d1);
            ps.setDate(5, d2);
            ps.setDate(6, d2);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new Produksi(rs.getInt(1), rs.getString(2), rs.getDate(3).toLocalDate(), rs.getInt(4),
                            rs.getString(5), rs.getString(6), rs.getBigDecimal(7), rs.getString(8), rs.getString(9),
                            rs.getBigDecimal(10), rs.getBigDecimal(11)));
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat produksi");
        }
        return hasil;
    }

    public List<ProduksiBahan> bahanDari(int idProduksi) {
        Otorisasi.wajib(Izin.TRANSAKSI_LIHAT);
        String sql = "SELECT pb.id_bahan, b.nama_bahan, b.satuan, pb.jumlah_dipakai, pb.harga_satuan "
                + "FROM produksi_bahan pb JOIN bahan_baku b ON b.id_bahan = pb.id_bahan WHERE pb.id_produksi = ? ORDER BY b.nama_bahan";
        List<ProduksiBahan> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection(); PreparedStatement ps = k.prepareStatement(sql)) {
            ps.setInt(1, idProduksi);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new ProduksiBahan(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4), rs.getBigDecimal(5)));
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat bahan produksi");
        }
        return hasil;
    }

    public List<BiayaProduksi> biayaDari(int idProduksi) {
        Otorisasi.wajib(Izin.TRANSAKSI_LIHAT);
        List<BiayaProduksi> hasil = new ArrayList<>();
        try (Connection k = DBConnection.getConnection();
             PreparedStatement ps = k.prepareStatement(
                     "SELECT jenis_biaya, jumlah_biaya, keterangan FROM biaya_produksi WHERE id_produksi = ? ORDER BY id_biaya")) {
            ps.setInt(1, idProduksi);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new BiayaProduksi(rs.getString(1), rs.getBigDecimal(2), rs.getString(3)));
                }
            }
        } catch (SQLException e) {
            throw DaoException.dari(e, "memuat biaya produksi");
        }
        return hasil;
    }

    /** Membatalkan produksi salah catat. Ditolak bila hasilnya sudah terjual atau rusak sehingga stok produk menjadi negatif. */
    public void hapus(int idProduksi) {
        Otorisasi.wajib(Izin.PRODUKSI_CATAT);
        Connection k = null;
        String kode;
        try {
            k = Transaksi.mulai();
            int idProduk;
            BigDecimal hasil;
            try (PreparedStatement ps = k.prepareStatement(
                    "SELECT kode_produksi, id_produk, jumlah_hasil FROM produksi WHERE id_produksi = ? FOR UPDATE")) {
                ps.setInt(1, idProduksi);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DaoException("Data produksi tidak ditemukan.");
                    }
                    kode = rs.getString(1);
                    idProduk = rs.getInt(2);
                    hasil = rs.getBigDecimal(3);
                }
            }
            try (PreparedStatement kunci = k.prepareStatement("SELECT 1 FROM produk WHERE id_produk = ? FOR UPDATE")) {
                kunci.setInt(1, idProduk);
                kunci.executeQuery().close();
            }
            try (PreparedStatement ps = k.prepareStatement("SELECT stok_saat_ini FROM v_stok_produk WHERE id_produk = ?")) {
                ps.setInt(1, idProduk);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getBigDecimal(1).subtract(hasil).signum() < 0) {
                        throw new DaoException("Produksi " + kode + " tidak dapat dibatalkan karena hasilnya sudah terjual atau tercatat rusak.");
                    }
                }
            }
            try (PreparedStatement ps = k.prepareStatement("DELETE FROM produksi WHERE id_produksi = ?")) {
                ps.setInt(1, idProduksi);
                ps.executeUpdate();
            }
            k.commit();
        } catch (SQLException e) {
            Transaksi.batalkan(k);
            throw DaoException.dari(e, "membatalkan produksi");
        } catch (RuntimeException e) {
            Transaksi.batalkan(k);
            throw e;
        } finally {
            Transaksi.tutup(k);
        }
        LogDao.catat("PRODUKSI", "hapus " + kode);
    }
}
