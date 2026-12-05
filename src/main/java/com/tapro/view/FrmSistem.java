package com.tapro.view;

import com.tapro.dao.DaoException;
import com.tapro.dao.KonfigurasiDao;
import com.tapro.dao.LogDao;
import com.tapro.ui.Kartu;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.awt.*;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

/** Halaman Sistem (Admin IT): konfigurasi aplikasi, log aktivitas (audit), dan cadangan database. */
public class FrmSistem extends JPanel implements Segarkan {

    private final KonfigurasiDao konfigDao = new KonfigurasiDao();
    private final LogDao logDao = new LogDao();
    private final JTextField txtNama = new JTextField(30);
    private final JTextField txtAlamat = new JTextField(30);
    private final JTextField txtTelepon = new JTextField(20);
    private final JTextField txtDump = new JTextField(30);
    private final KartuTabelBaca kartuLog;

    public FrmSistem() {
        super(new BorderLayout());
        setBackground(Tema.LATAR);
        setName("halamanSistem");
        txtNama.setName("txtNamaUsaha");
        txtAlamat.setName("txtAlamatUsaha");
        txtTelepon.setName("txtTeleponUsaha");
        txtDump.setName("txtLokasiDump");
        kartuLog = new KartuTabelBaca("Log Aktivitas", "Cari pengguna, aksi, atau keterangan...",
                new String[]{"Waktu", "Pengguna", "Aksi", "Keterangan"}, -1, new int[0], kata -> {
                    List<Object[]> baris = new ArrayList<>();
                    DateTimeFormatter f = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
                    for (LogDao.Log l : logDao.cari(kata, null, null, null, 500)) {
                        baris.add(new Object[]{l.waktu().format(f), l.username() == null ? "-" : l.username(), l.aksi(),
                                l.keterangan() == null ? "" : l.keterangan()});
                    }
                    return baris;
                });
        JTabbedPane tab = new JTabbedPane();
        tab.setName("tabSistem");
        tab.addTab("Konfigurasi", bungkus(buatKonfigurasi()));
        tab.addTab("Log Aktivitas", bungkus(kartuLog));
        tab.addTab("Cadangan Database", bungkus(buatCadangan()));
        add(tab, BorderLayout.CENTER);
        jalankan(this::muatKonfigurasi);
    }

    private static JPanel bungkus(JComponent isi) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Tema.LATAR);
        p.setBorder(BorderFactory.createEmptyBorder(18, 28, 24, 28));
        p.add(isi, BorderLayout.NORTH);
        return p;
    }

    private JComponent buatKonfigurasi() {
        JPanel f = new JPanel(new GridBagLayout());
        f.setOpaque(false);
        baris(f, 0, "Nama usaha", txtNama);
        baris(f, 1, "Alamat", txtAlamat);
        baris(f, 2, "Telepon", txtTelepon);
        baris(f, 3, "Lokasi mysqldump", txtDump);
        JButton simpan = Tema.utama(new JButton("Simpan Konfigurasi"));
        simpan.setName("btnSimpanKonfigurasi");
        simpan.setPreferredSize(new Dimension(190, 40));
        simpan.addActionListener(e -> jalankan(this::simpanKonfigurasi));
        JPanel t = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        t.setOpaque(false);
        t.add(simpan);
        Kartu k = new Kartu(new BorderLayout(0, 12)).isi(18, 24, 18, 24);
        k.add(Tema.judulKartu("Konfigurasi Aplikasi"), BorderLayout.NORTH);
        k.add(f, BorderLayout.CENTER);
        k.add(t, BorderLayout.SOUTH);
        return k;
    }

    private static void baris(JPanel p, int y, String label, JComponent isi) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = y;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(5, 0, 5, 14);
        JLabel l = Tema.labelIsian(label);
        l.setPreferredSize(new Dimension(140, l.getPreferredSize().height));
        p.add(l, g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 0, 5, 0);
        p.add(isi, g);
    }

    private JComponent buatCadangan() {
        JButton btn = Tema.utama(new JButton("Cadangkan Sekarang"));
        btn.setName("btnCadangkan");
        btn.setPreferredSize(new Dimension(190, 40));
        btn.addActionListener(e -> jalankan(this::cadangkan));
        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setOpaque(false);
        isi.add(Tema.keterangan("Menyimpan seluruh isi database ke satu berkas .sql memakai mysqldump. "
                + "Atur lokasi mysqldump pada tab Konfigurasi bila tidak ada di PATH."), BorderLayout.NORTH);
        JPanel t = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        t.setOpaque(false);
        t.add(btn);
        isi.add(t, BorderLayout.CENTER);
        Kartu k = new Kartu(new BorderLayout(0, 12)).isi(18, 24, 18, 24);
        k.add(Tema.judulKartu("Cadangan Database"), BorderLayout.NORTH);
        k.add(isi, BorderLayout.CENTER);
        return k;
    }

    private void muatKonfigurasi() {
        Map<String, String> c = konfigDao.semua();
        txtNama.setText(c.getOrDefault(KonfigurasiDao.NAMA_USAHA, ""));
        txtAlamat.setText(c.getOrDefault(KonfigurasiDao.ALAMAT_USAHA, ""));
        txtTelepon.setText(c.getOrDefault(KonfigurasiDao.TELEPON_USAHA, ""));
        txtDump.setText(c.getOrDefault(KonfigurasiDao.LOKASI_MYSQLDUMP, ""));
    }

    private void simpanKonfigurasi() {
        Map<String, String> n = new LinkedHashMap<>();
        n.put(KonfigurasiDao.NAMA_USAHA, Validator.wajibMaks(txtNama, "Nama usaha", 255));
        n.put(KonfigurasiDao.ALAMAT_USAHA, Validator.opsionalMaks(txtAlamat, "Alamat", 255));
        n.put(KonfigurasiDao.TELEPON_USAHA, Validator.opsionalMaks(txtTelepon, "Telepon", 50));
        n.put(KonfigurasiDao.LOKASI_MYSQLDUMP, Validator.opsionalMaks(txtDump, "Lokasi mysqldump", 255));
        konfigDao.simpan(n);
        JOptionPane.showMessageDialog(this, "Konfigurasi disimpan.", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
    }

    private void cadangkan() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("tapro-cadangan-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")) + ".sql"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        long ukuran = konfigDao.cadangkan(fc.getSelectedFile());
        JOptionPane.showMessageDialog(this, "Cadangan selesai (" + ukuran / 1024 + " KB):\n" + fc.getSelectedFile().getAbsolutePath(),
                "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        kartuLog.segarkan();
    }

    private void jalankan(Runnable r) {
        try {
            r.run();
        } catch (ValidationException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
            if (e.getFokus() != null) {
                e.getFokus().requestFocusInWindow();
            }
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void segarkan() {
        kartuLog.segarkan();
        jalankan(this::muatKonfigurasi);
    }
}
