package com.tapro.view;

import com.tapro.dao.PemasokDao;
import com.tapro.model.Pemasok;
import com.tapro.util.Validator;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.*;

/** Form data master Pemasok (KF-03). */
public class FrmPemasok extends FrmMasterBase<Pemasok> {

    private final JTextField txtNamaPemasok = new JTextField(24);
    private final JTextField txtNoTelp = new JTextField(16);
    private final JTextField txtAlamat = new JTextField(30);

    public FrmPemasok() {
        super("Data Pemasok", "pemasok", new PemasokDao(),
                new String[]{"ID", "Nama Pemasok", "No. Telepon", "Alamat"}, null);
        txtNamaPemasok.setName("txtNamaPemasok");
        txtNoTelp.setName("txtNoTelp");
        txtAlamat.setName("txtAlamat");
        mulai();
        sembunyikanKolom(0);                       // kolom ID tidak ditampilkan
    }

    @Override
    protected JPanel buatPanelIsian() {
        JPanel p = new JPanel(new GridBagLayout());
        tambahBaris(p, 0, "Nama pemasok", txtNamaPemasok);
        tambahBaris(p, 1, "No. telepon", txtNoTelp);
        tambahBaris(p, 2, "Alamat", txtAlamat);
        return p;
    }

    @Override
    protected Pemasok bacaForm(Pemasok lama) {
        Pemasok p = new Pemasok();
        p.setIdPemasok(lama == null ? 0 : lama.getIdPemasok());
        p.setNamaPemasok(Validator.wajibMaks(txtNamaPemasok, "Nama pemasok", 100));
        String telp = Validator.opsionalMaks(txtNoTelp, "No. telepon", 20);
        if (telp != null) {
            Validator.pola(telp, "[0-9+\\-() ]+", "No. telepon hanya boleh berisi angka, spasi, +, -, dan tanda kurung.", txtNoTelp);
        }
        p.setNoTelp(telp);
        p.setAlamat(Validator.opsionalMaks(txtAlamat, "Alamat", 255));
        return p;
    }

    @Override
    protected void isiForm(Pemasok p) {
        txtNamaPemasok.setText(p.getNamaPemasok());
        txtNoTelp.setText(p.getNoTelp() == null ? "" : p.getNoTelp());
        txtAlamat.setText(p.getAlamat() == null ? "" : p.getAlamat());
    }

    @Override
    protected void kosongkanForm() {
        txtNamaPemasok.setText("");
        txtNoTelp.setText("");
        txtAlamat.setText("");
    }

    @Override
    protected Object[] baris(Pemasok p) {
        return new Object[]{p.getIdPemasok(), p.getNamaPemasok(),
                p.getNoTelp() == null ? "" : p.getNoTelp(), p.getAlamat() == null ? "" : p.getAlamat()};
    }

    @Override
    protected int idDari(Pemasok p) {
        return p.getIdPemasok();
    }

    @Override
    protected Component fokusAwal() {
        return txtNamaPemasok;
    }
}
