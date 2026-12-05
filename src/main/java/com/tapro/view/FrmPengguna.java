package com.tapro.view;

import com.tapro.dao.PenggunaDao;
import com.tapro.model.Pengguna;
import com.tapro.util.Session;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.*;

/** Form data master Pengguna (KF-02). Kata sandi hanya di-hash oleh DAO, tidak pernah ditampilkan. */
public class FrmPengguna extends FrmMasterBase<Pengguna> {

    private final JTextField txtNamaLengkap = new JTextField(24);
    private final JTextField txtUsername = new JTextField(16);
    private final JPasswordField txtSandi = new JPasswordField(16);
    private final JComboBox<String> cmbPeran = new JComboBox<>(new String[]{"owner", "admin", "petugas"});
    private final JCheckBox chkAktif = new JCheckBox("Akun aktif", true);

    public FrmPengguna() {
        super("Data Pengguna", "pengguna", new PenggunaDao(),
                new String[]{"ID", "Nama Lengkap", "Username", "Peran", "Status"},
                new String[]{"Semua peran", "owner", "admin", "petugas"});
        txtNamaLengkap.setName("txtNamaLengkap");
        txtUsername.setName("txtUsername");
        txtSandi.setName("txtSandi");
        cmbPeran.setName("cmbPeran");
        chkAktif.setName("chkAktif");
        mulai();
        kolomStatus(3, 4);
        sembunyikanKolom(0);                       // kolom ID tidak ditampilkan
    }

    @Override
    protected JPanel buatPanelIsian() {
        JPanel p = new JPanel(new GridBagLayout());
        tambahBaris(p, 0, "Nama lengkap", txtNamaLengkap);
        tambahBaris(p, 1, "Username", txtUsername);
        tambahBaris(p, 2, "Kata sandi", txtSandi);
        tambahBaris(p, 3, "Peran (admin = Admin IT)", cmbPeran);
        tambahBaris(p, 4, "", chkAktif);
        return p;
    }

    @Override
    protected Pengguna bacaForm(Pengguna lama) {
        Pengguna p = new Pengguna();
        p.setIdPengguna(lama == null ? 0 : lama.getIdPengguna());
        p.setNamaLengkap(Validator.wajibMaks(txtNamaLengkap, "Nama lengkap", 100));
        String user = Validator.wajibMaks(txtUsername, "Username", 30);
        p.setUsername(Validator.pola(user, "[A-Za-z0-9_]{4,30}",
                "Username 4 sampai 30 karakter dan hanya boleh berisi huruf, angka, dan garis bawah.", txtUsername));
        String sandi = new String(txtSandi.getPassword());
        boolean wajibSandi = lama == null;                    // saat menambah, sandi wajib; saat mengubah, boleh dikosongkan
        if (wajibSandi && sandi.isEmpty()) {
            throw new ValidationException("Kata sandi wajib diisi untuk pengguna baru.", txtSandi);
        }
        if (!sandi.isEmpty() && sandi.length() < 6) {
            throw new ValidationException("Kata sandi minimal 6 karakter.", txtSandi);
        }
        p.setPasswordBaru(sandi);
        p.setPeran((String) cmbPeran.getSelectedItem());
        p.setAktif(chkAktif.isSelected());
        // Akun yang sedang dipakai tidak boleh diturunkan atau dinonaktifkan sendiri.
        Pengguna saya = Session.getPengguna();
        if (lama != null && saya != null && lama.getIdPengguna() == saya.getIdPengguna()
                && (!p.isAktif() || !Pengguna.ADMIN.equals(p.getPeran()))) {
            throw new ValidationException("Akun yang sedang dipakai tidak boleh dinonaktifkan atau diturunkan perannya.", chkAktif);
        }
        return p;
    }

    @Override
    protected void periksaSebelumHapus(Pengguna p) {
        Pengguna saya = Session.getPengguna();
        if (saya != null && saya.getIdPengguna() == p.getIdPengguna()) {
            throw new ValidationException("Akun yang sedang dipakai tidak dapat dihapus.", txtUsername);
        }
    }

    @Override
    protected void isiForm(Pengguna p) {
        txtNamaLengkap.setText(p.getNamaLengkap());
        txtUsername.setText(p.getUsername());
        txtSandi.setText("");                                 // hash tidak pernah ditampilkan
        cmbPeran.setSelectedItem(p.getPeran());
        chkAktif.setSelected(p.isAktif());
    }

    @Override
    protected void kosongkanForm() {
        txtNamaLengkap.setText("");
        txtUsername.setText("");
        txtSandi.setText("");
        cmbPeran.setSelectedIndex(2);
        chkAktif.setSelected(true);
    }

    @Override
    protected Object[] baris(Pengguna p) {
        return new Object[]{p.getIdPengguna(), p.getNamaLengkap(), p.getUsername(), p.getPeran(), p.isAktif() ? "Aktif" : "Nonaktif"};
    }

    @Override
    protected int idDari(Pengguna p) {
        return p.getIdPengguna();
    }

    @Override
    protected Component fokusAwal() {
        return txtNamaLengkap;
    }
}
