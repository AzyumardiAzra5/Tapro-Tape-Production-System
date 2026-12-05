package com.tapro.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.tapro.model.Pengguna;
import com.tapro.ui.GambarLogo;
import com.tapro.ui.HalamanGulir;
import com.tapro.ui.Ikon;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.Session;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.*;

/**
 * Form utama: sidebar gelap yang dapat di-scroll di kiri, bilah judul di atas, dan area halaman
 * (CardLayout, setiap halaman dapat digulir) di tengah. Menu disusun menurut peran: menu yang tidak
 * boleh diakses petugas tidak ditampilkan sama sekali. Modul yang belum dibuat menampilkan halaman sementara.
 */
public class FrmUtama extends JFrame {

    private static final int LEBAR_SIDEBAR = 284;

    private final CardLayout kartuLayout = new CardLayout();
    private final JPanel konten = new JPanel(kartuLayout);
    private final JLabel lblJudul = new JLabel("Dashboard");
    private final JPanel panelMenu = new JPanel();
    private final Map<String, ItemSidebar> semuaItem = new HashMap<>();
    /** Halaman yang sudah dibuat, agar tidak dibuat ganda. */
    private final Map<String, JComponent> halaman = new HashMap<>();
    private ItemSidebar itemAktif;

    public FrmUtama() {
        setTitle("TAPRO - Tape Production System");
        try {
            setTitle("TAPRO - " + new com.tapro.dao.KonfigurasiDao().ambil(com.tapro.dao.KonfigurasiDao.NAMA_USAHA, "Tape Production System"));
        } catch (RuntimeException e) {
            // judul bawaan tetap dipakai bila konfigurasi tidak dapat dibaca
        }
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Image ikon = Tema.gambar("/img/ikon-app.png");
        if (ikon != null) {
            setIconImage(ikon);
        }
        Rectangle layar = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(1000, layar.width), Math.min(600, layar.height)));
        setSize(Math.min(1320, layar.width), Math.min(780, layar.height));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        konten.setBackground(Tema.LATAR);
        JPanel kanan = new JPanel(new BorderLayout());
        kanan.setBackground(Tema.LATAR);
        kanan.add(buatBilahAtas(), BorderLayout.NORTH);
        kanan.add(konten, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(buatSidebar(), BorderLayout.WEST);
        add(kanan, BorderLayout.CENTER);

        buka("Dashboard", "Dashboard", Ikon.DASHBOARD, PanelDashboard::new);
    }

    // ------------------------------------------------------------------ bilah atas
    private JPanel buatBilahAtas() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS),
                BorderFactory.createEmptyBorder(0, 28, 0, 28)));
        bar.setPreferredSize(new Dimension(100, 68));
        lblJudul.setFont(Tema.tebal(21f));
        lblJudul.setName("lblJudulHalaman");
        String tgl = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID")));
        JLabel lblTanggal = new JLabel(tgl);
        lblTanggal.setFont(Tema.reguler(14f));
        lblTanggal.setForeground(Tema.TEKS_REDUP);
        bar.add(lblJudul, BorderLayout.WEST);
        bar.add(lblTanggal, BorderLayout.EAST);
        return bar;
    }

    // ------------------------------------------------------------------ sidebar
    private JPanel buatSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Tema.GELAP);
        sidebar.setPreferredSize(new Dimension(LEBAR_SIDEBAR, 100));

        // kepala: logo
        JPanel kepala = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        kepala.setOpaque(false);
        kepala.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.GARIS_GELAP),
                BorderFactory.createEmptyBorder(24, 20, 22, 20)));
        kepala.add(new GambarLogo("/img/logo-tapro.png", 150));

        // menu (dapat di-scroll bila layar pendek)
        panelMenu.setLayout(new BoxLayout(panelMenu, BoxLayout.Y_AXIS));
        panelMenu.setBackground(Tema.GELAP);
        panelMenu.setBorder(BorderFactory.createEmptyBorder(6, 14, 14, 14));
        susunMenu();
        JScrollPane scroll = new JScrollPane(panelMenu,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setName("scrollSidebar");
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.GELAP);
        scroll.setBackground(Tema.GELAP);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getVerticalScrollBar().setBackground(Tema.GELAP);
        scroll.getVerticalScrollBar().putClientProperty(FlatClientProperties.STYLE,
                "showButtons:false; width:10; thumbInsets:2,2,2,2; thumbArc:999; trackArc:0; thumb:#3A3D4A;"
                + "hoverThumbColor:#4F5365; pressedThumbColor:#5E6376; track:#16171D; trackInsets:0,0,0,0");

        sidebar.add(kepala, BorderLayout.NORTH);
        sidebar.add(scroll, BorderLayout.CENTER);
        sidebar.add(buatKaki(), BorderLayout.SOUTH);
        return sidebar;
    }

    /**
     * Menyusun menu menurut peran. Admin melihat semua menu; petugas hanya melihat menu yang boleh
     * diaksesnya (menu data master dan produksi tidak ditampilkan). Laporan berada sebagai tab
     * "Laporan" pada halaman terkait dan hanya muncul untuk admin.
     */
    private void susunMenu() {
        Pengguna pengguna = Session.getPengguna();
        grup("MENU");
        tambah("Dashboard", Ikon.DASHBOARD, PanelDashboard::new);

        if (pengguna.isOwner()) {                       // Owner: memantau, tanpa mencatat transaksi
            grup("PEMANTAUAN");
            tambah("Penjualan", Ikon.PENJUALAN, FrmPenjualan::new);
            tambah("Pembelian Bahan", Ikon.PEMBELIAN, FrmPembelian::new);
            tambah("Produksi", Ikon.PRODUKSI, FrmProduksi::new);
            tambah("Produk Rusak", Ikon.RUSAK, FrmProdukRusak::new);
            grup("PERSEDIAAN");
            tambah("Stok", Ikon.STOK_PRODUK, FrmStok::new);
            grup("LAPORAN");
            tambah("Laporan", Ikon.LAPORAN, PanelLaporan::new);
        } else if (pengguna.isAdmin()) {                // Admin IT: akun, master, sistem; tanpa transaksi bisnis
            grup("PENGGUNA DAN SISTEM");
            tambah("Pengguna", Ikon.USERS, FrmPengguna::new);
            tambah("Sistem", Ikon.INFO, FrmSistem::new);
            grup("DATA MASTER");
            tambah("Pemasok", Ikon.PEMASOK, FrmPemasok::new);
            tambah("Bahan Baku", Ikon.BAHAN, FrmBahanBaku::new);
            tambah("Produk", Ikon.PRODUK, FrmProduk::new);
            grup("LAPORAN");
            tambah("Laporan", Ikon.LAPORAN, PanelLaporan::new);
        } else {                                        // Petugas/Kasir: operasional harian
            grup("TRANSAKSI");
            tambah("Penjualan", Ikon.PENJUALAN, FrmPenjualan::new);
            tambah("Pembelian Bahan", Ikon.PEMBELIAN, FrmPembelian::new);
            tambah("Produksi", Ikon.PRODUKSI, FrmProduksi::new);
            tambah("Produk Rusak", Ikon.RUSAK, FrmProdukRusak::new);
            grup("PERSEDIAAN");
            tambah("Stok", Ikon.STOK_PRODUK, FrmStok::new);
            grup("LAPORAN");
            tambah("Laporan", Ikon.LAPORAN, PanelLaporan::new);
        }
    }

    private void grup(String nama) {
        JLabel l = new JLabel(nama);
        Font f = Tema.tebal(11.5f);
        l.setFont(f.deriveFont(Map.of(TextAttribute.TRACKING, 0.09f)));
        l.setForeground(Tema.TEKS_GELAP_REDUP);
        l.setBorder(BorderFactory.createEmptyBorder(panelMenu.getComponentCount() == 0 ? 10 : 22, 16, 8, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelMenu.add(l);
    }

    /** Menambah item menu. {@code pembuat} null berarti modul belum tersedia. */
    private void tambah(String nama, Ikon ikon, Supplier<? extends JComponent> pembuat) {
        ItemSidebar item = new ItemSidebar(nama, ikon);
        item.setName("menu" + nama.replace(" ", ""));
        item.addActionListener(e -> buka(nama, nama, ikon, pembuat));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelMenu.add(item);
        panelMenu.add(Box.createVerticalStrut(3));
        semuaItem.put(nama, item);
    }

    private JPanel buatKaki() {
        JPanel kaki = new JPanel();
        kaki.setLayout(new BoxLayout(kaki, BoxLayout.Y_AXIS));
        kaki.setBackground(Tema.GELAP);
        kaki.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.GARIS_GELAP),
                BorderFactory.createEmptyBorder(16, 18, 18, 18)));

        Pengguna p = Session.getPengguna();
        String nama = p == null ? "Tamu" : p.getNamaLengkap();
        String peran = p == null ? "-" : p.getNamaPeran();

        JPanel profil = new JPanel(new BorderLayout(12, 0));
        profil.setOpaque(false);
        profil.setAlignmentX(Component.LEFT_ALIGNMENT);
        profil.add(new Avatar(nama.isEmpty() ? "?" : nama.substring(0, 1).toUpperCase()), BorderLayout.WEST);
        JPanel teks = new JPanel();
        teks.setOpaque(false);
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        JLabel lblNama = new JLabel(nama);
        lblNama.setName("lblPengguna");
        lblNama.setFont(Tema.tebal(14.5f));
        lblNama.setForeground(Color.WHITE);
        JLabel lblPeran = new JLabel(peran);
        lblPeran.setName("lblPeran");
        lblPeran.setFont(Tema.reguler(13f));
        lblPeran.setForeground(Tema.TEKS_GELAP_REDUP);
        teks.add(Box.createVerticalGlue());
        teks.add(lblNama);
        teks.add(lblPeran);
        teks.add(Box.createVerticalGlue());
        profil.add(teks, BorderLayout.CENTER);

        JButton logout = new JButton("Logout", Ikon.LOGOUT.ikon(20, Color.WHITE));
        logout.setName("menuLogout");
        logout.setIconTextGap(12);
        logout.setFont(Tema.semi(14.5f));
        logout.setForeground(Color.WHITE);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.setFocusable(false);
        logout.putClientProperty(FlatClientProperties.STYLE,
                "background:#23252F; foreground:#FFFFFF; hoverBackground:#2E3140; pressedBackground:#383B4C;"
                + "borderWidth:0; focusWidth:0; arc:14; margin:11,16,11,16");
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.addActionListener(e -> logout());

        kaki.add(profil);
        kaki.add(Box.createVerticalStrut(16));
        kaki.add(logout);
        return kaki;
    }

    private static String kapital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ------------------------------------------------------------------ navigasi
    /** Membuka halaman; bila sudah pernah dibuka, datanya dimuat ulang lalu ditampilkan. */
    private void buka(String kunci, String judul, Ikon ikon, Supplier<? extends JComponent> pembuat) {
        JComponent h = halaman.get(kunci);
        if (h == null) {
            h = pembuat == null ? new PanelSegera(judul, ikon) : pembuat.get();
            halaman.put(kunci, h);
            konten.add(new HalamanGulir(h), kunci);   // setiap halaman dapat digulir
        } else if (h instanceof Segarkan s) {
            s.segarkan();
        }
        kartuLayout.show(konten, kunci);
        lblJudul.setText(judul);
        ItemSidebar baru = semuaItem.get(kunci);
        if (itemAktif != null) {
            itemAktif.setAktif(false);
        }
        if (baru != null) {
            baru.setAktif(true);
            itemAktif = baru;
        }
    }

    private void logout() {
        Object[] pilihan = {"Ya, Keluar", "Batal"};
        int jawab = JOptionPane.showOptionDialog(this, "Yakin ingin keluar dari akun ini?", "Konfirmasi Logout",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, pilihan, pilihan[1]);
        if (jawab != 0) {
            return;
        }
        com.tapro.dao.LogDao.catat("LOGOUT", null);
        Session.keluar();
        dispose();
        new FrmLogin().setVisible(true);
    }

    // ------------------------------------------------------------------ komponen sidebar
    /** Tombol menu sidebar: ikon + teks, latar aksen saat aktif, redup saat dinonaktifkan. */
    private static final class ItemSidebar extends JButton {
        private final Ikon ikon;
        private boolean aktif;

        ItemSidebar(String teks, Ikon ikon) {
            super(teks);
            this.ikon = ikon;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setRolloverEnabled(true);
            setHorizontalAlignment(SwingConstants.LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Dimension d = new Dimension(Integer.MAX_VALUE, 44);
            setMaximumSize(d);
            setPreferredSize(new Dimension(100, 44));
            setMinimumSize(new Dimension(50, 44));
        }

        void setAktif(boolean aktif) {
            this.aktif = aktif;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            boolean hidup = isEnabled();
            if (aktif) {
                g2.setColor(Tema.AKSEN);
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));
            } else if (hidup && getModel().isRollover()) {
                g2.setColor(Tema.GELAP_2);
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));
            }
            Color warna = aktif ? Tema.TEKS_DI_AKSEN : hidup ? Tema.TEKS_SIDEBAR : new Color(0x5B5F6B);
            Icon ic = ikon.ikon(21, warna);
            ic.paintIcon(this, g2, 16, (h - ic.getIconHeight()) / 2);
            Font f = aktif ? Tema.semi(14f) : Tema.medium(14f);
            g2.setFont(f);
            g2.setColor(warna);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), 16 + ic.getIconWidth() + 14, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Lingkaran berinisial pengguna. */
    private static final class Avatar extends JComponent {
        private final String inisial;

        Avatar(String inisial) {
            this.inisial = inisial;
            setPreferredSize(new Dimension(46, 46));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Tema.AKSEN);
            g2.fill(new Ellipse2D.Double(0, 0, getWidth(), getHeight()));
            g2.setColor(Tema.TEKS_DI_AKSEN);
            g2.setFont(Tema.tebal(19f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(inisial, (getWidth() - fm.stringWidth(inisial)) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
