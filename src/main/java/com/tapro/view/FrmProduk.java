package com.tapro.view;

import com.tapro.dao.ProdukDao;
import com.tapro.model.Produk;
import com.tapro.util.Format;
import com.tapro.util.Validator;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.*;

/** Form data master Produk (KF-05). */
public class FrmProduk extends FrmMasterBase<Produk> {

    private static final String[] SATUAN = {"bungkus", "botol", "kg", "buah", "pak", "kotak"};

    private final JTextField txtNamaProduk = new JTextField(24);
    private final JComboBox<String> cmbSatuan = new JComboBox<>(SATUAN);
    private final JTextField txtHargaJual = new JTextField(12);
    private final JCheckBox chkAktif = new JCheckBox("Produk dijual (aktif)", true);

    public FrmProduk() {
        super("Data Produk", "produk", new ProdukDao(),
                new String[]{"ID", "Nama Produk", "Satuan", "Harga Jual", "Status", "Stok Saat Ini"},
                new String[]{"Semua status", "Aktif", "Nonaktif"});
        txtNamaProduk.setName("txtNamaProduk");
        cmbSatuan.setName("cmbSatuan");
        txtHargaJual.setName("txtHargaJual");
        chkAktif.setName("chkAktif");
        mulai();
        kolomKanan(3, 5);
        kolomStatus(4);
        sembunyikanKolom(0);                       // kolom ID tidak ditampilkan
    }

    @Override
    protected JPanel buatPanelIsian() {
        JPanel p = new JPanel(new GridBagLayout());
        tambahBaris(p, 0, "Nama produk", txtNamaProduk);
        tambahBaris(p, 1, "Satuan", cmbSatuan);
        tambahBaris(p, 2, "Harga jual (Rp)", txtHargaJual);
        tambahBaris(p, 3, "", chkAktif);
        return p;
    }

    @Override
    protected Produk bacaForm(Produk lama) {
        Produk p = new Produk();
        p.setIdProduk(lama == null ? 0 : lama.getIdProduk());
        p.setNamaProduk(Validator.wajibMaks(txtNamaProduk, "Nama produk", 80));
        p.setSatuan((String) cmbSatuan.getSelectedItem());
        p.setHargaJual(Validator.angkaNolAtauLebih(txtHargaJual, "Harga jual"));
        p.setAktif(chkAktif.isSelected());
        return p;
    }

    @Override
    protected void isiForm(Produk p) {
        txtNamaProduk.setText(p.getNamaProduk());
        cmbSatuan.setSelectedItem(p.getSatuan());
        txtHargaJual.setText(p.getHargaJual().stripTrailingZeros().toPlainString());
        chkAktif.setSelected(p.isAktif());
    }

    @Override
    protected void kosongkanForm() {
        txtNamaProduk.setText("");
        cmbSatuan.setSelectedIndex(0);
        txtHargaJual.setText("0");
        chkAktif.setSelected(true);
    }

    @Override
    protected Object[] baris(Produk p) {
        return new Object[]{p.getIdProduk(), p.getNamaProduk(), p.getSatuan(), Format.rupiah(p.getHargaJual()),
                p.isAktif() ? "Aktif" : "Nonaktif", Format.angka(p.getStokSaatIni())};
    }

    @Override
    protected int idDari(Produk p) {
        return p.getIdProduk();
    }

    @Override
    protected Component fokusAwal() {
        return txtNamaProduk;
    }
}
