package com.tapro.view;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.dao.ProdukDao;
import com.tapro.dao.ProduksiDao;
import com.tapro.dao.RusakDao;
import com.tapro.model.Produk;
import com.tapro.model.Produksi;
import com.tapro.model.ProdukRusak;
import com.tapro.util.Format;
import com.tapro.util.Validator;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;

/** Produk rusak/gagal. Petugas mencatat (mengurangi stok produk jadi); Owner hanya melihat. */
public class FrmProdukRusak extends HalamanCatatan<ProdukRusak> {

    private final RusakDao dao = new RusakDao();
    private final JTextField txtTanggal = new JTextField(10);
    private final JComboBox<Pilihan> cmbProduk = new JComboBox<>();
    private final JComboBox<Pilihan> cmbBatch = new JComboBox<>();
    private final JTextField txtJumlah = new JTextField(10);
    private final JTextField txtPenyebab = new JTextField(24);
    private final JLabel lblStok = new JLabel("-");

    public FrmProdukRusak() {
        super("ProdukRusak", "Catat Produk Rusak", "Riwayat Produk Rusak",
                new String[]{"Tanggal", "Produk", "Batch Produksi", "Jumlah", "Penyebab", "Dicatat oleh"},
                Otorisasi.boleh(Izin.RUSAK_CATAT));
        txtTanggal.setName("txtTanggal");
        cmbProduk.setName("cmbProduk");
        cmbBatch.setName("cmbBatch");
        txtJumlah.setName("txtJumlah");
        txtPenyebab.setName("txtPenyebab");
        mulai();
    }

    @Override
    protected JPanel buatPanelIsian() {
        JPanel p = new JPanel(new GridBagLayout());
        pasang(p, 0, 0, "Tanggal", txtTanggal);
        pasang(p, 0, 2, "Produk", cmbProduk);
        pasang(p, 1, 0, "Jumlah rusak", txtJumlah);
        pasang(p, 1, 2, "Stok tersedia", lblStok);
        pasang(p, 2, 0, "Batch (opsional)", cmbBatch);
        pasang(p, 2, 2, "Penyebab", txtPenyebab);
        cmbProduk.addActionListener(e -> {
            muatBatch();
            Pilihan pl = (Pilihan) cmbProduk.getSelectedItem();
            lblStok.setText(pl == null || pl.id() == 0 ? "-" : stokProduk.getOrDefault(pl.id(), "-"));
        });
        return p;
    }

    private final java.util.Map<Integer, String> stokProduk = new java.util.HashMap<>();

    @Override
    protected void muatPilihan() {
        if (!Otorisasi.boleh(Izin.RUSAK_CATAT)) {
            return;
        }
        Pilihan dulu = (Pilihan) cmbProduk.getSelectedItem();
        stokProduk.clear();
        cmbProduk.removeAllItems();
        cmbProduk.addItem(new Pilihan(0, "-- Pilih Produk --"));
        for (Produk p : new ProdukDao().daftarAktifDenganStok()) {
            cmbProduk.addItem(new Pilihan(p.getIdProduk(), p.getNamaProduk()));
            stokProduk.put(p.getIdProduk(), Format.angka(p.getStokSaatIni()) + " " + p.getSatuan());
        }
        if (dulu != null && dulu.id() != 0) {
            for (int i = 0; i < cmbProduk.getItemCount(); i++) {
                if (cmbProduk.getItemAt(i).id() == dulu.id()) {
                    cmbProduk.setSelectedIndex(i);
                }
            }
        }
    }

    private void muatBatch() {
        cmbBatch.removeAllItems();
        cmbBatch.addItem(new Pilihan(0, "(tanpa batch)"));
        Pilihan pl = (Pilihan) cmbProduk.getSelectedItem();
        if (pl == null || pl.id() == 0) {
            return;
        }
        for (Produksi x : new ProduksiDao().cari("", null, null)) {
            if (x.idProduk() == pl.id()) {
                cmbBatch.addItem(new Pilihan(x.id(), x.kode() + " (" + Format.tanggal(x.tanggal()) + ")"));
            }
        }
    }

    @Override
    protected void simpan() {
        LocalDate tgl = Validator.tanggal(txtTanggal, "Tanggal");
        Validator.pilih(cmbProduk, "Pilih produk.");
        BigDecimal jumlah = Validator.angkaPositif(txtJumlah, "Jumlah");
        String sebab = Validator.opsionalMaks(txtPenyebab, "Penyebab", 150);
        Pilihan batch = (Pilihan) cmbBatch.getSelectedItem();
        dao.simpan(tgl, ((Pilihan) cmbProduk.getSelectedItem()).id(), batch == null || batch.id() == 0 ? null : batch.id(), jumlah, sebab);
        JOptionPane.showMessageDialog(this, "Produk rusak dicatat. Stok produk berkurang.", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    protected void kosongkan() {
        txtTanggal.setText(Format.tanggal(LocalDate.now()));
        if (cmbProduk.getItemCount() > 0) {
            cmbProduk.setSelectedIndex(0);
        }
        txtJumlah.setText("");
        txtPenyebab.setText("");
    }

    @Override
    protected List<ProdukRusak> muat(String kata, LocalDate dari, LocalDate sampai) {
        return dao.cari(kata, dari, sampai);
    }

    @Override
    protected Object[] baris(ProdukRusak r) {
        return new Object[]{Format.tanggal(r.tanggal()), r.namaProduk(), r.kodeProduksi() == null ? "-" : r.kodeProduksi(),
                Format.angka(r.jumlah()) + " " + r.satuan(), r.penyebab() == null ? "" : r.penyebab(), r.namaPetugas()};
    }

    @Override
    protected void hapus(ProdukRusak r) {
        dao.hapus(r.id());
    }

    @Override
    protected int[] kolomKanan() {
        return new int[]{3};
    }
}
