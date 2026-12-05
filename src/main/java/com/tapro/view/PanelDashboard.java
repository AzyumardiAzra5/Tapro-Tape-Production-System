package com.tapro.view;

import com.tapro.dao.DaoException;
import com.tapro.dao.DashboardDao;
import com.tapro.dao.LogDao;
import com.tapro.dao.PenggunaDao;
import com.tapro.dao.StokDao;
import com.tapro.model.Pengguna;
import com.tapro.ui.GrafikBatang;
import com.tapro.ui.Kartu;
import com.tapro.ui.LencanaStatus;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.Format;
import com.tapro.util.Session;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Dashboard menurut peran. Owner: kinerja usaha 30 hari (omzet, pembelian, produksi), transaksi terbaru,
 * bahan menipis, dan aktivitas operasional. Admin IT: kondisi akun dan keamanan (tanpa data bisnis).
 * Petugas/Kasir: angka operasional miliknya dan stok produk jadi. Seluruh data dari DAO yang memeriksa peran.
 */
public class PanelDashboard extends JPanel implements Segarkan {

    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("dd-MM HH:mm");

    private final DashboardDao dao = new DashboardDao();
    private final Pengguna pengguna = Session.getPengguna();
    private final KartuStat[] kartu;
    private final DefaultTableModel modelKiri;
    private final DefaultTableModel modelKanan;
    private final JTable tblKiri;
    private final JTable tblKanan;
    private final GrafikBatang grafik = new GrafikBatang();
    private final String judulKiri;
    private final String judulKanan;

    public PanelDashboard() {
        super(new BorderLayout(0, 18));
        setBackground(Tema.LATAR);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        if (pengguna.isOwner()) {
            kartu = stat("Omzet 30 Hari", "Transaksi Selesai 30 Hari", "Pembelian Bahan 30 Hari", "Biaya Produksi 30 Hari", "Bahan Menipis");
            judulKiri = "Transaksi Terbaru";
            judulKanan = "Aktivitas Operasional Terbaru";
            modelKiri = modelBaca("No. Transaksi", "Tanggal", "Status", "Total");
            modelKanan = modelBaca("Waktu", "Petugas", "Aktivitas");
        } else if (pengguna.isAdmin()) {
            kartu = stat("Total Akun", "Akun Aktif", "Login 24 Jam", "Login Gagal 24 Jam");
            judulKiri = "Aktivitas Sistem Terbaru";
            judulKanan = "Komposisi Akun";
            modelKiri = modelBaca("Waktu", "Pengguna", "Aksi", "Keterangan");
            modelKanan = modelBaca("Peran", "Jumlah");
        } else {
            kartu = stat("Penjualan Saya 30 Hari", "Pesanan Saya Menunggu", "Produk Tersedia", "Produk Habis");
            judulKiri = "Transaksi Saya Terbaru";
            judulKanan = "Stok Produk Jadi";
            modelKiri = modelBaca("No. Transaksi", "Tanggal", "Status", "Total");
            modelKanan = modelBaca("Produk", "Stok");
        }
        tblKiri = new JTable(modelKiri);
        tblKanan = new JTable(modelKanan);
        tblKiri.setName("tblDashboardKiri");
        tblKanan.setName("tblDashboardKanan");
        JPanel baris = new JPanel(new GridLayout(1, kartu.length, 16, 0));
        baris.setOpaque(false);
        for (int i = 0; i < kartu.length; i++) {
            kartu[i].setName("kartu" + i);
            baris.add(kartu[i]);
        }
        baris.setPreferredSize(new Dimension(100, 124));
        if (pengguna.isOwner()) {                        // Owner: grafik omzet harian di bawah kartu angka
            Kartu kartuGrafik = new Kartu(new BorderLayout(0, 8)).isi(16, 22, 12, 22);
            kartuGrafik.add(Tema.judulKartu("Penjualan 30 Hari Terakhir (transaksi selesai)"), BorderLayout.NORTH);
            kartuGrafik.add(grafik, BorderLayout.CENTER);
            JPanel atas = new JPanel(new BorderLayout(0, 18));
            atas.setOpaque(false);
            atas.add(baris, BorderLayout.NORTH);
            atas.add(kartuGrafik, BorderLayout.CENTER);
            add(atas, BorderLayout.NORTH);
        } else {
            add(baris, BorderLayout.NORTH);
        }
        add(buatBagianBawah(), BorderLayout.CENTER);
        susunTabel();
        segarkan();
    }

    private static KartuStat[] stat(String... judul) {
        KartuStat[] k = new KartuStat[judul.length];
        for (int i = 0; i < k.length; i++) {
            k[i] = new KartuStat(judul[i]);
        }
        for (KartuStat kartu : k) {
            kartu.saudara = k;
        }
        return k;
    }

    private static DefaultTableModel modelBaca(String... kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int baris, int kolomKe) {
                return false;
            }
        };
    }

    private JPanel buatBagianBawah() {
        Kartu kiri = new Kartu(new BorderLayout(0, 12)).isi(20, 22, 20, 22);
        kiri.add(Tema.judulKartu(judulKiri), BorderLayout.NORTH);
        JScrollPane spKiri = new JScrollPane(tblKiri);
        Tema.gayaTabel(spKiri);
        Tema.tinggiTabel(spKiri, tblKiri, 8);
        kiri.add(spKiri, BorderLayout.CENTER);

        Kartu kanan = new Kartu(new BorderLayout(0, 12)).isi(20, 22, 20, 22);
        kanan.add(Tema.judulKartu(judulKanan), BorderLayout.NORTH);
        JScrollPane spKanan = new JScrollPane(tblKanan);
        Tema.gayaTabel(spKanan);
        Tema.tinggiTabel(spKanan, tblKanan, 8);
        kanan.add(spKanan, BorderLayout.CENTER);

        JPanel bawah = new JPanel(new GridBagLayout());
        bawah.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0;
        g.weightx = 5;
        g.insets = new Insets(0, 0, 0, 16);
        bawah.add(kiri, g);
        g.gridx = 1;
        g.weightx = 3;
        g.insets = new Insets(0, 0, 0, 0);
        bawah.add(kanan, g);
        return bawah;
    }

    private void susunTabel() {
        DefaultTableCellRenderer kanan = new DefaultTableCellRenderer();
        kanan.setHorizontalAlignment(SwingConstants.CENTER);
        if (!pengguna.isAdmin()) {
            int[] lebar = {170, 110, 100, 120};
            for (int i = 0; i < lebar.length; i++) {
                tblKiri.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
            }
            tblKiri.getColumnModel().getColumn(2).setCellRenderer(new LencanaStatus());
            tblKiri.getColumnModel().getColumn(3).setCellRenderer(kanan);
        } else {
            tblKiri.getColumnModel().getColumn(0).setPreferredWidth(110);
            tblKiri.getColumnModel().getColumn(1).setPreferredWidth(90);
            tblKiri.getColumnModel().getColumn(2).setPreferredWidth(130);
            tblKiri.getColumnModel().getColumn(3).setPreferredWidth(260);
            tblKanan.getColumnModel().getColumn(0).setCellRenderer(new LencanaStatus());
            tblKanan.getColumnModel().getColumn(1).setCellRenderer(kanan);
        }
        if (pengguna.isPetugas()) {
            DefaultTableCellRenderer stok = new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean fokus, int r, int c) {
                    Component k = super.getTableCellRendererComponent(t, v, sel, fokus, r, c);
                    boolean habis = v != null && v.toString().startsWith("Habis");
                    k.setForeground(habis ? Tema.BAHAYA : Tema.TEKS);
                    k.setFont(habis ? Tema.semi(14f) : Tema.reguler(14f));
                    return k;
                }
            };
            stok.setHorizontalAlignment(SwingConstants.CENTER);
            tblKanan.getColumnModel().getColumn(1).setCellRenderer(stok);
        }
        for (JTable t : new JTable[]{tblKiri, tblKanan}) {
            t.setFocusable(false);
            t.setRowSelectionAllowed(false);
        }
    }

    @Override
    public void segarkan() {
        try {
            if (pengguna.isOwner()) {
                isiOwner();
            } else if (pengguna.isAdmin()) {
                isiAdmin();
            } else {
                isiPetugas();
            }
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void isiTransaksi(Integer idSaya) {
        modelKiri.setRowCount(0);
        for (DashboardDao.TransaksiTerbaru t : dao.transaksiTerbaru(8, idSaya)) {
            modelKiri.addRow(new Object[]{t.noTransaksi(), Format.tanggal(t.tanggal()), t.status(), Format.rupiah(t.total())});
        }
    }

    private void isiOwner() {
        DashboardDao.RingkasanOwner r = dao.ringkasanOwner();
        kartu[0].setNilai(Format.rupiah(r.omzet30Hari()));
        kartu[1].setNilai(String.valueOf(r.transaksi30Hari()));
        kartu[2].setNilai(Format.rupiah(r.pembelian30Hari()));
        kartu[3].setNilai(Format.rupiah(r.biayaProduksi30Hari()));
        kartu[4].setNilai(String.valueOf(r.bahanMenipis()), r.bahanMenipis() > 0);
        isiTransaksi(null);
        grafik.setData(dao.penjualanHarian(30));
        modelKanan.setRowCount(0);
        for (LogDao.Log l : new LogDao().operasionalTerbaru(8)) {
            modelKanan.addRow(new Object[]{l.waktu().format(JAM), l.username(), l.keterangan()});
        }
    }

    private void isiAdmin() {
        PenggunaDao.RingkasanAkun r = new PenggunaDao().ringkasan();
        kartu[0].setNilai(String.valueOf(r.total()));
        kartu[1].setNilai(String.valueOf(r.aktif()));
        kartu[2].setNilai(String.valueOf(r.login24Jam()));
        kartu[3].setNilai(String.valueOf(r.loginGagal24Jam()), r.loginGagal24Jam() > 0);
        modelKiri.setRowCount(0);
        for (LogDao.Log l : new LogDao().sistemTerbaru(8)) {
            modelKiri.addRow(new Object[]{l.waktu().format(JAM), l.username() == null ? "-" : l.username(), l.aksi(),
                    l.keterangan() == null ? "" : l.keterangan()});
        }
        modelKanan.setRowCount(0);
        modelKanan.addRow(new Object[]{"owner", r.owner()});
        modelKanan.addRow(new Object[]{"admin", r.admin()});
        modelKanan.addRow(new Object[]{"petugas", r.petugas()});
    }

    private void isiPetugas() {
        DashboardDao.RingkasanPetugas r = dao.ringkasanPetugas(pengguna.getIdPengguna());
        kartu[0].setNilai(String.valueOf(r.penjualanSaya30Hari()));
        kartu[1].setNilai(String.valueOf(r.pesananSayaMenunggu()));
        kartu[2].setNilai(String.valueOf(r.produkTersedia()));
        kartu[3].setNilai(String.valueOf(r.produkHabis()), r.produkHabis() > 0);
        isiTransaksi(pengguna.getIdPengguna());
        modelKanan.setRowCount(0);
        for (DashboardDao.StokProduk s : dao.stokProduk(8)) {
            boolean habis = s.stok().compareTo(BigDecimal.ZERO) <= 0;
            modelKanan.addRow(new Object[]{s.nama(), habis ? "Habis" : Format.angka(s.stok()) + " " + s.satuan()});
        }
    }

    /** Kartu gelap berisi judul kecil dan angka besar berwarna aksen; ukuran angka SERAGAM pada satu baris kartu. */
    private static final class KartuStat extends Kartu {
        private final String judul;
        private String nilai = "-";
        private boolean waspada;
        private KartuStat[] saudara = new KartuStat[0];

        KartuStat(String judul) {
            super(null);
            this.judul = judul;
            warna(Tema.GELAP);
            garis(null);
        }

        void setNilai(String nilai) {
            setNilai(nilai, false);
        }

        void setNilai(String nilai, boolean waspada) {
            this.nilai = nilai;
            this.waspada = waspada;
            repaint();
            for (KartuStat k : saudara) {          // ukuran seragam berubah bila nilai terpanjang berganti
                k.repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            g2.setFont(Tema.reguler(13.5f));
            g2.setColor(new Color(0xD1D5DB));
            FontMetrics fj = g2.getFontMetrics();
            g2.drawString(judul, (w - fj.stringWidth(judul)) / 2, (int) (h * 0.30));

            float ukuran = ukuranSeragam(g2);
            Font f = Tema.tebal(ukuran);
            FontMetrics fm = g2.getFontMetrics(f);
            g2.setFont(f);
            g2.setColor(waspada ? new Color(0xF87171) : Tema.AKSEN);
            g2.drawString(nilai, (w - fm.stringWidth(nilai)) / 2, (int) (h * 0.72) + fm.getAscent() / 4);
            g2.dispose();
        }

        /** Ukuran terbesar yang muat untuk semua kartu satu baris, sehingga angkanya sama besar. */
        private float ukuranSeragam(Graphics2D g2) {
            float terkecil = 32f;
            KartuStat[] semua = saudara.length == 0 ? new KartuStat[]{this} : saudara;
            for (KartuStat k : semua) {
                float u = 32f;
                while (u > 16f && g2.getFontMetrics(Tema.tebal(u)).stringWidth(k.nilai) > getWidth() - 28) {
                    u -= 1f;
                }
                terkecil = Math.min(terkecil, u);
            }
            return terkecil;
        }
    }
}
