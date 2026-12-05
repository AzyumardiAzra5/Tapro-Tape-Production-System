package com.tapro.view;

import com.tapro.dao.BahanBakuDao;
import com.tapro.model.BahanBaku;
import com.tapro.util.Format;
import com.tapro.util.Validator;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.*;

/** Form data master Bahan Baku (KF-04). */
public class FrmBahanBaku extends FrmMasterBase<BahanBaku> {

    private static final String[] SATUAN = {"kg", "gram", "lembar", "ikat", "bungkus", "botol", "liter", "buah"};

    private final JTextField txtNamaBahan = new JTextField(24);
    private final JComboBox<String> cmbSatuan = new JComboBox<>(SATUAN);
    private final JTextField txtStokMinimum = new JTextField(10);

    public FrmBahanBaku() {
        super("Data Bahan Baku", "bahan baku", new BahanBakuDao(),
                new String[]{"ID", "Nama Bahan", "Satuan", "Stok Minimum", "Stok Saat Ini"},
                filterSatuan());
        txtNamaBahan.setName("txtNamaBahan");
        cmbSatuan.setName("cmbSatuan");
        txtStokMinimum.setName("txtStokMinimum");
        mulai();
        kolomKanan(3, 4);
        sembunyikanKolom(0);                       // kolom ID tidak ditampilkan
    }

    private static String[] filterSatuan() {
        String[] hasil = new String[SATUAN.length + 1];
        hasil[0] = "Semua satuan";
        System.arraycopy(SATUAN, 0, hasil, 1, SATUAN.length);
        return hasil;
    }

    @Override
    protected JPanel buatPanelIsian() {
        JPanel p = new JPanel(new GridBagLayout());
        tambahBaris(p, 0, "Nama bahan", txtNamaBahan);
        tambahBaris(p, 1, "Satuan", cmbSatuan);
        tambahBaris(p, 2, "Stok minimum", txtStokMinimum);
        return p;
    }

    @Override
    protected BahanBaku bacaForm(BahanBaku lama) {
        BahanBaku b = new BahanBaku();
        b.setIdBahan(lama == null ? 0 : lama.getIdBahan());
        b.setNamaBahan(Validator.wajibMaks(txtNamaBahan, "Nama bahan", 80));
        b.setSatuan((String) cmbSatuan.getSelectedItem());
        b.setStokMinimum(Validator.angkaNolAtauLebih(txtStokMinimum, "Stok minimum"));
        return b;
    }

    @Override
    protected void isiForm(BahanBaku b) {
        txtNamaBahan.setText(b.getNamaBahan());
        cmbSatuan.setSelectedItem(b.getSatuan());
        txtStokMinimum.setText(b.getStokMinimum().stripTrailingZeros().toPlainString());
    }

    @Override
    protected void kosongkanForm() {
        txtNamaBahan.setText("");
        cmbSatuan.setSelectedIndex(0);
        txtStokMinimum.setText("0");
    }

    @Override
    protected Object[] baris(BahanBaku b) {
        return new Object[]{b.getIdBahan(), b.getNamaBahan(), b.getSatuan(),
                Format.angka(b.getStokMinimum()), Format.angka(b.getStokSaatIni())};
    }

    @Override
    protected int idDari(BahanBaku b) {
        return b.getIdBahan();
    }

    @Override
    protected Component fokusAwal() {
        return txtNamaBahan;
    }
}
