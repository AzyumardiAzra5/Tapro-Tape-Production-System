package com.tapro.view;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.dao.BahanBakuDao;
import com.tapro.dao.PemasokDao;
import com.tapro.dao.PembelianDao;
import com.tapro.model.BahanBaku;
import com.tapro.model.Pemasok;
import com.tapro.model.PembelianBahan;
import com.tapro.util.Format;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;

/** Pembelian bahan baku. Petugas mencatat; Owner hanya melihat daftar. Stok bahan bertambah otomatis (view). */
public class FrmPembelian extends HalamanCatatan<PembelianBahan> {

    private final PembelianDao dao = new PembelianDao();
    private final JTextField txtTanggal = new JTextField(10);
    private final JComboBox<Pilihan> cmbBahan = new JComboBox<>();
    private final JComboBox<Pilihan> cmbPemasok = new JComboBox<>();
    private final JTextField txtJumlah = new JTextField(10);
    private final JTextField txtHarga = new JTextField(10);
    private final JTextField txtKeterangan = new JTextField(24);
    private final JLabel lblTotal = new JLabel("Rp 0");

    public FrmPembelian() {
        super("PembelianBahan", "Catat Pembelian Bahan Baku", "Riwayat Pembelian",
                new String[]{"Tanggal", "Bahan", "Pemasok", "Jumlah", "Harga Satuan", "Total", "Dicatat oleh"},
                Otorisasi.boleh(Izin.PEMBELIAN_CATAT));
        txtTanggal.setName("txtTanggal");
        cmbBahan.setName("cmbBahan");
        cmbPemasok.setName("cmbPemasok");
        txtJumlah.setName("txtJumlah");
        txtHarga.setName("txtHarga");
        txtKeterangan.setName("txtKeterangan");
        mulai();
    }

    @Override
    protected JPanel buatPanelIsian() {
        JPanel p = new JPanel(new GridBagLayout());
        pasang(p, 0, 0, "Tanggal", txtTanggal);
        pasang(p, 0, 2, "Bahan baku", cmbBahan);
        pasang(p, 1, 0, "Pemasok", cmbPemasok);
        pasang(p, 1, 2, "Jumlah", txtJumlah);
        pasang(p, 2, 0, "Harga satuan", txtHarga);
        pasang(p, 2, 2, "Total", lblTotal);
        pasang(p, 3, 0, "Keterangan", txtKeterangan);
        java.awt.event.KeyAdapter hitung = new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                hitungTotal();
            }
        };
        txtJumlah.addKeyListener(hitung);
        txtHarga.addKeyListener(hitung);
        return p;
    }

    private void hitungTotal() {
        try {
            BigDecimal j = new BigDecimal(txtJumlah.getText().trim().replace(',', '.'));
            BigDecimal h = new BigDecimal(txtHarga.getText().trim().replace(',', '.'));
            lblTotal.setText(Format.rupiah(j.multiply(h)));
        } catch (NumberFormatException e) {
            lblTotal.setText("Rp 0");
        }
    }

    @Override
    protected void muatPilihan() {
        if (!Otorisasi.boleh(Izin.PEMBELIAN_CATAT)) {
            return;
        }
        Pilihan bahanTerpilih = (Pilihan) cmbBahan.getSelectedItem();
        Pilihan pemasokTerpilih = (Pilihan) cmbPemasok.getSelectedItem();
        cmbBahan.removeAllItems();
        cmbBahan.addItem(new Pilihan(0, "-- Pilih Bahan --"));
        for (BahanBaku b : new BahanBakuDao().cari("", null)) {
            cmbBahan.addItem(new Pilihan(b.getIdBahan(), b.getNamaBahan() + " (" + b.getSatuan() + ")"));
        }
        cmbPemasok.removeAllItems();
        cmbPemasok.addItem(new Pilihan(0, "-- Pilih Pemasok --"));
        for (Pemasok s : new PemasokDao().cari("", null)) {
            cmbPemasok.addItem(new Pilihan(s.getIdPemasok(), s.getNamaPemasok()));
        }
        pilihUlang(cmbBahan, bahanTerpilih);
        pilihUlang(cmbPemasok, pemasokTerpilih);
    }

    private static void pilihUlang(JComboBox<Pilihan> c, Pilihan dulu) {
        if (dulu == null || dulu.id() == 0) {
            return;
        }
        for (int i = 0; i < c.getItemCount(); i++) {
            if (c.getItemAt(i).id() == dulu.id()) {
                c.setSelectedIndex(i);
            }
        }
    }

    @Override
    protected void simpan() {
        LocalDate tgl = Validator.tanggal(txtTanggal, "Tanggal");
        if (tgl.isAfter(LocalDate.now())) {
            throw new ValidationException("Tanggal pembelian tidak boleh di masa depan.", txtTanggal);
        }
        Validator.pilih(cmbBahan, "Pilih bahan baku.");
        Validator.pilih(cmbPemasok, "Pilih pemasok.");
        BigDecimal jumlah = Validator.angkaPositif(txtJumlah, "Jumlah");
        BigDecimal harga = Validator.angkaNolAtauLebih(txtHarga, "Harga satuan");
        String ket = Validator.opsionalMaks(txtKeterangan, "Keterangan", 255);
        dao.simpan(new PembelianBahan(0, tgl, ((Pilihan) cmbBahan.getSelectedItem()).id(), null, null,
                ((Pilihan) cmbPemasok.getSelectedItem()).id(), null, jumlah, harga, null, ket));
        JOptionPane.showMessageDialog(this, "Pembelian berhasil dicatat. Stok bahan bertambah.", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    protected void kosongkan() {
        txtTanggal.setText(Format.tanggal(LocalDate.now()));
        if (cmbBahan.getItemCount() > 0) {
            cmbBahan.setSelectedIndex(0);
            cmbPemasok.setSelectedIndex(0);
        }
        txtJumlah.setText("");
        txtHarga.setText("");
        txtKeterangan.setText("");
        lblTotal.setText("Rp 0");
    }

    @Override
    protected List<PembelianBahan> muat(String kata, LocalDate dari, LocalDate sampai) {
        return dao.cari(kata, dari, sampai);
    }

    @Override
    protected Object[] baris(PembelianBahan b) {
        return new Object[]{Format.tanggal(b.tanggal()), b.namaBahan(), b.namaPemasok(),
                Format.angka(b.jumlah()) + " " + b.satuan(), Format.rupiah(b.hargaSatuan()), Format.rupiah(b.total()), b.namaPetugas()};
    }

    @Override
    protected void hapus(PembelianBahan b) {
        dao.hapus(b.id());
    }

    @Override
    protected int[] kolomKanan() {
        return new int[]{3, 4, 5};
    }
}
