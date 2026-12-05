package com.tapro.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.tapro.dao.DaoException;
import com.tapro.dao.PenggunaDao;
import com.tapro.model.Pengguna;
import com.tapro.ui.GambarLogo;
import com.tapro.ui.HalamanGulir;
import com.tapro.ui.Ikon;
import com.tapro.ui.Kartu;
import com.tapro.ui.Tema;
import com.tapro.util.PasswordUtil;
import com.tapro.util.Session;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;

/**
 * Form login TAPRO: kartu dua sisi (kiri gelap berisi logo, kanan putih berisi isian).
 * Tidak ada perintah SQL di kelas ini (SQL berada di package dao).
 */
public class FrmLogin extends JFrame {

    private static final int LEBAR_KARTU = 1000;
    private static final int TINGGI_KARTU = 540;
    private static final int RADIUS = 30;

    private final JTextField txtUsername = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();
    private final JButton btnMasuk = new JButton("MASUK");
    private final JLabel lblGalat = new JLabel(" ");
    private final PenggunaDao penggunaDao = new PenggunaDao();

    public FrmLogin() {
        setTitle("Login - TAPRO");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Image ikon = Tema.gambar("/img/ikon-app.png");
        if (ikon != null) {
            setIconImage(ikon);
        }
        txtUsername.setName("txtUsername");
        txtPassword.setName("txtPassword");
        btnMasuk.setName("btnMasuk");
        lblGalat.setName("lblGalat");

        JPanel latar = new JPanel(new GridBagLayout());
        latar.setBackground(Tema.LATAR);
        latar.add(new KartuLogin());
        setContentPane(new HalamanGulir(latar));   // dapat digulir bila jendela pendek

        getRootPane().setDefaultButton(btnMasuk); // tekan Enter = Masuk
        Rectangle layar = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(900, layar.width), Math.min(560, layar.height)));
        setSize(Math.min(1240, layar.width), Math.min(780, layar.height));
        setLocationRelativeTo(null);
        SwingUtilities.invokeLater(txtUsername::requestFocusInWindow);
    }

    // ------------------------------------------------------------------ tampilan
    /** Kartu dua sisi dengan bayangan lembut dan sudut membulat. */
    private final class KartuLogin extends JPanel {
        private static final int MARGIN = 30;

        KartuLogin() {
            super(new GridLayout(1, 2));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(MARGIN, MARGIN, MARGIN, MARGIN));
            add(buatSisiKiri());
            add(buatSisiKanan());
            setPreferredSize(new Dimension(LEBAR_KARTU + 2 * MARGIN, TINGGI_KARTU + 2 * MARGIN));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = MARGIN;
            int y = MARGIN;
            int w = getWidth() - 2 * MARGIN;
            int h = getHeight() - 2 * MARGIN;
            g2.setColor(new Color(20, 22, 34, 3));
            for (int e = 22; e >= 1; e--) {                        // bayangan lembut berlapis
                g2.fill(new RoundRectangle2D.Double(x - e, y - e + 12, w + 2 * e, h + 2 * e, (RADIUS + e) * 2, (RADIUS + e) * 2));
            }
            Shape bentuk = new RoundRectangle2D.Double(x, y, w, h, RADIUS * 2, RADIUS * 2);
            g2.setClip(bentuk);
            g2.setColor(Tema.GELAP);
            g2.fillRect(x, y, w / 2, h);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + w / 2, y, w - w / 2, h);
            g2.dispose();
        }
    }

    private JPanel buatSisiKiri() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(56, 60, 40, 48));

        GambarLogo logo = new GambarLogo("/img/logo-tapro.png", 250);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(logo);
        p.add(Box.createVerticalStrut(34));

        Kartu garis = new Kartu().warna(Tema.AKSEN).garis(null).radius(2);
        garis.setPreferredSize(new Dimension(58, 5));
        garis.setMaximumSize(new Dimension(58, 5));
        garis.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(garis);
        p.add(Box.createVerticalStrut(44));

        JLabel h1 = new JLabel("Kelola Produksi,");
        h1.setFont(Tema.tebal(34f));
        h1.setForeground(Color.WHITE);
        h1.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel h2 = new JLabel("Catat Setiap Proses");
        h2.setFont(Tema.tebal(34f).deriveFont(AffineTransform.getShearInstance(-0.2, 0)));
        h2.setForeground(Tema.AKSEN);
        h2.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        h2.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(h1);
        p.add(Box.createVerticalStrut(2));
        p.add(h2);
        p.add(Box.createVerticalGlue());

        JLabel hak = new JLabel("\u00A9 2026 TAPRO \u00B7 Harum Sari, Kuningan");
        hak.setFont(Tema.reguler(12.5f));
        hak.setForeground(new Color(0x7B8090));
        hak.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(hak);
        return p;
    }

    private JPanel buatSisiKanan() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(40, 62, 30, 62));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;

        JLabel judul = new JLabel("Selamat Datang!");
        judul.setFont(Tema.tebal(32f));
        g.gridy = 0;
        p.add(judul, g);

        JLabel sub = Tema.keterangan("Masuk untuk mengelola produksi dan penjualan tape.");
        sub.setFont(Tema.reguler(14.5f));
        g.gridy = 1;
        g.insets = new Insets(6, 0, 34, 0);
        p.add(sub, g);

        g.gridy = 2;
        g.insets = new Insets(0, 0, 8, 0);
        p.add(labelBesar("Username"), g);

        gayaIsian(txtUsername, Ikon.USER, "Masukkan username");
        g.gridy = 3;
        g.insets = new Insets(0, 0, 20, 0);
        g.ipady = 12;
        p.add(txtUsername, g);

        g.ipady = 0;
        g.gridy = 4;
        g.insets = new Insets(0, 0, 8, 0);
        p.add(labelBesar("Kata Sandi"), g);

        gayaIsian(txtPassword, Ikon.LOCK, "Masukkan kata sandi");
        g.gridy = 5;
        g.insets = new Insets(0, 0, 0, 0);
        g.ipady = 12;
        p.add(txtPassword, g);

        Tema.utama(btnMasuk);
        btnMasuk.setFont(Tema.tebal(14.5f));
        btnMasuk.putClientProperty(FlatClientProperties.STYLE,
                "default.background:#D8A25E; default.foreground:#1E1409; default.hoverBackground:#E2B272;"
                + "default.pressedBackground:#C48D49; default.borderColor:#D8A25E; default.focusedBorderColor:#D8A25E;"
                + "background:#D8A25E; foreground:#1E1409; hoverBackground:#E2B272; pressedBackground:#C48D49;"
                + "borderWidth:0; focusWidth:0; arc:14; margin:12,18,12,18");
        g.gridy = 6;
        g.insets = new Insets(30, 0, 0, 0);
        g.ipady = 12;
        p.add(btnMasuk, g);

        lblGalat.setFont(Tema.medium(13f));
        lblGalat.setForeground(Tema.BAHAYA);
        g.gridy = 7;
        g.ipady = 0;
        g.insets = new Insets(14, 0, 0, 0);
        p.add(lblGalat, g);

        JLabel bantu = new JLabel("<html>Akun dibuat oleh admin.<br>Lupa kata sandi? Hubungi admin.</html>");
        bantu.setFont(Tema.reguler(13f));
        bantu.setForeground(Tema.TEKS_REDUP);
        g.gridy = 8;
        g.weighty = 1;
        g.insets = new Insets(10, 0, 0, 0);
        p.add(bantu, g);

        btnMasuk.addActionListener(e -> prosesLogin());
        txtUsername.addActionListener(e -> txtPassword.requestFocusInWindow());
        return p;
    }

    private static JLabel labelBesar(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(Tema.semi(14f));
        return l;
    }

    private static void gayaIsian(JTextField f, Ikon ikon, String petunjuk) {
        f.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, petunjuk);
        f.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, ikon.ikon(18, Tema.TEKS_REDUP));
        f.putClientProperty(FlatClientProperties.STYLE,
                "arc:14; focusWidth:1; borderColor:#D5D8DF; focusedBorderColor:#D8A25E; background:#FFFFFF;"
                + "margin:2,6,2,6");
        f.setFont(Tema.reguler(14.5f));
    }

    // ------------------------------------------------------------------ perilaku
    private void tampilkanGalat(String pesan) {
        lblGalat.setText(pesan);
    }

    private void prosesLogin() {
        tampilkanGalat(" ");
        String username = txtUsername.getText().trim();
        String sandi = new String(txtPassword.getPassword());

        if (username.isEmpty() || sandi.isEmpty()) {
            tampilkanGalat("Username dan kata sandi wajib diisi.");
            (username.isEmpty() ? txtUsername : txtPassword).requestFocusInWindow();
            return;
        }
        try {
            Pengguna pengguna = penggunaDao.cariByUsername(username);
            boolean valid = pengguna != null && pengguna.isAktif()
                    && PasswordUtil.verifikasi(sandi, pengguna.getPasswordHash());
            if (!valid) {
                String sebab = pengguna == null ? "username tidak dikenal" : !pengguna.isAktif() ? "akun nonaktif" : "kata sandi salah";
                com.tapro.dao.LogDao.catat(pengguna == null ? null : pengguna.getIdPengguna(), username, "LOGIN_GAGAL", sebab);
                tampilkanGalat("Username atau kata sandi salah, atau akun nonaktif.");
                txtPassword.setText("");
                txtPassword.requestFocusInWindow();
                return;
            }
            Session.masuk(pengguna);
            com.tapro.dao.LogDao.catat("LOGIN", "masuk sebagai " + pengguna.getNamaPeran());
            new FrmUtama().setVisible(true);
            dispose();
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(), "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        }
    }
}
