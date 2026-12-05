package com.tapro.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.tapro.dao.DaoException;
import com.tapro.dao.PenjualanDao;
import com.tapro.dao.ProdukDao;
import com.tapro.model.Penjualan;
import com.tapro.model.PenjualanDetail;
import com.tapro.model.Produk;
import com.tapro.ui.Ikon;
import com.tapro.ui.Kartu;
import com.tapro.ui.LencanaStatus;
import com.tapro.ui.Paginasi;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.Format;
import com.tapro.util.Session;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Halaman transaksi Penjualan (master-detail, Gambar 7). Tab "Transaksi Baru" mencatat header dan
 * rincian produk lalu menyimpannya sekaligus; tab "Riwayat" menampilkan transaksi dan mengubah statusnya.
 * Kelas ini tidak berisi perintah SQL; akses data lewat {@link PenjualanDao} dan {@link ProdukDao}.
 */
public class FrmPenjualan extends JPanel implements Segarkan {

    private static final String PILIH_PRODUK = "-- Pilih Produk --";

    private final PenjualanDao penjualanDao = new PenjualanDao();
    private final ProdukDao produkDao = new ProdukDao();

    // ---- header ----
    private final JTextField txtNoTransaksi = new JTextField("(otomatis)", 16);
    private final JTextField txtTanggal = new JTextField(10);
    private final JTextField txtPembeli = new JTextField(16);
    private final JComboBox<String> cmbMetode = new JComboBox<>(new String[]{"tunai", "transfer"});
    private final JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"selesai", "dipesan"});
    private final JTextField txtTglAmbil = new JTextField(10);
    private final JTextField txtBayar = new JTextField(10);
    private final JLabel lblKembali = new JLabel("Rp 0");
    // ---- detail ----
    private final JComboBox<Produk> cmbProduk = new JComboBox<>();
    private final JLabel lblStok = new JLabel("0");
    private final JTextField txtHarga = new JTextField(10);
    private final JTextField txtJumlah = new JTextField(8);
    private final JButton btnTambahItem = new JButton("Tambah Item");
    private final JButton btnHapusItem = new JButton("Hapus Item");
    private final DefaultTableModel modelDetail = new DefaultTableModel(
            new Object[]{"No", "Produk", "Jumlah", "Harga Satuan", "Subtotal"}, 0) {
        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    };
    private final JTable tblDetail = new JTable(modelDetail);
    private final JLabel lblTotal = new JLabel("Rp 0", SwingConstants.RIGHT);
    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnReset = new JButton("Reset");
    private final List<PenjualanDetail> daftarItem = new ArrayList<>();
    // ---- riwayat ----
    private final JTextField txtCariRiwayat = new JTextField(16);
    private final JComboBox<String> cmbStatusRiwayat = new JComboBox<>(new String[]{"Semua status", "dipesan", "selesai", "batal"});
    private final JButton btnCariRiwayat = new JButton("Cari");
    private final DefaultTableModel modelRiwayat = new DefaultTableModel(
            kolomRiwayat(), 0) {
        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    };
    private final JTable tblRiwayat = new JTable(modelRiwayat);
    private final DefaultTableModel modelRincian = new DefaultTableModel(
            new Object[]{"Produk", "Jumlah", "Harga Satuan", "Subtotal"}, 0) {
        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    };
    private final JTable tblRincian = new JTable(modelRincian);
    private final JButton btnSelesai = new JButton("Tandai Selesai");
    private final JButton btnBatalkan = new JButton("Batalkan Transaksi");
    private final JButton btnStruk = new JButton("Cetak Struk");
    private List<Penjualan> riwayatSemua = new ArrayList<>();   // seluruh hasil pencarian
    private List<Penjualan> riwayat = new ArrayList<>();        // bagian pada halaman aktif
    private final JScrollPane gulirRiwayat = new JScrollPane(tblRiwayat);
    private final Paginasi paginasiRiwayat = new Paginasi(10, this::isiRiwayat);

    public FrmPenjualan() {
        super(new BorderLayout());
        setBackground(Tema.LATAR);
        setName("halamanPenjualan");
        txtNoTransaksi.setEditable(false);
        beriNama();
        JTabbedPane tab = new JTabbedPane();
        tab.setName("tabPenjualan");
        if (!owner()) {                                       // hanya petugas/kasir yang mencatat transaksi
            tab.addTab("Transaksi Baru", buatTabTransaksi());
        }
        tab.addTab(owner() ? "Riwayat Penjualan" : "Riwayat dan Status", buatTabRiwayat());
        add(tab, BorderLayout.CENTER);
        gayaKomponen();
        pasangEvent();
        if (!owner()) {
            reset();
        }
        jalankan(this::muatRiwayat);
    }

    /** Owner hanya memantau (riwayat semua transaksi); petugas/kasir mencatat dan mengubah status. */
    private static boolean owner() {
        return Session.getPengguna() != null && Session.getPengguna().isOwner();
    }

    /** Owner melihat kolom "Dicatat oleh"; petugas hanya melihat transaksinya sendiri. */
    private static Object[] kolomRiwayat() {
        return owner()
                ? new Object[]{"No. Transaksi", "Tanggal", "Pembeli", "Metode", "Status", "Total", "Dicatat oleh"}
                : new Object[]{"No. Transaksi", "Tanggal", "Pembeli", "Metode", "Status", "Total"};
    }

    private void beriNama() {
        txtNoTransaksi.setName("txtNoTransaksi");
        txtTanggal.setName("txtTanggal");
        txtPembeli.setName("txtPembeli");
        cmbMetode.setName("cmbMetode");
        cmbStatus.setName("cmbStatus");
        txtTglAmbil.setName("txtTglAmbil");
        cmbProduk.setName("cmbProduk");
        lblStok.setName("lblStok");
        txtHarga.setName("txtHarga");
        txtJumlah.setName("txtJumlah");
        btnTambahItem.setName("btnTambahItem");
        btnHapusItem.setName("btnHapusItem");
        tblDetail.setName("tblDetail");
        lblTotal.setName("lblTotal");
        btnSimpan.setName("btnSimpan");
        btnReset.setName("btnReset");
        txtCariRiwayat.setName("txtCariRiwayat");
        cmbStatusRiwayat.setName("cmbStatusRiwayat");
        btnCariRiwayat.setName("btnCariRiwayat");
        tblRiwayat.setName("tblRiwayat");
        btnSelesai.setName("btnSelesai");
        btnBatalkan.setName("btnBatalkan");
        btnStruk.setName("btnStruk");
    }

    // ------------------------------------------------------------------ tampilan
    private void gayaKomponen() {
        Tema.utama(btnSimpan);
        Tema.sekunder(btnReset);
        Tema.sekunder(btnTambahItem);
        Tema.bahaya(btnHapusItem);
        Tema.sekunder(btnCariRiwayat);
        Tema.utama(btnSelesai);
        Tema.bahaya(btnBatalkan);
        Tema.sekunder(btnStruk);
        txtCariRiwayat.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "No. transaksi atau nama pembeli...");
        txtCariRiwayat.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Ikon.SEARCH.ikon(17, Tema.TEKS_REDUP));
        txtCariRiwayat.setColumns(26);
        lblStok.setFont(Tema.semi(14f));
        txtHarga.setEditable(false);                          // harga selalu mengikuti master produk (dikunci juga di DAO)
        txtHarga.setToolTipText("Harga mengikuti master produk. Admin IT mengubahnya pada menu Produk.");
        txtBayar.setName("txtBayar");
        lblKembali.setName("lblKembali");
        lblKembali.setFont(Tema.semi(14f));
        btnSelesai.setVisible(!owner());
        btnBatalkan.setVisible(!owner());
        tblRiwayat.getColumnModel().getColumn(4).setCellRenderer(new LencanaStatus());
    }

    private static JPanel halaman() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(Tema.LATAR);
        p.setBorder(BorderFactory.createEmptyBorder(18, 28, 22, 28));
        return p;
    }

    private JPanel buatTabTransaksi() {
        JPanel header = new JPanel(new GridBagLayout());
        header.setOpaque(false);
        pasang(header, 0, 0, "No. transaksi", txtNoTransaksi);
        pasang(header, 0, 2, "Tanggal", txtTanggal);
        pasang(header, 0, 4, "Status", cmbStatus);
        pasang(header, 1, 0, "Nama pembeli", txtPembeli);
        pasang(header, 1, 2, "Metode bayar", cmbMetode);
        pasang(header, 1, 4, "Tgl. ambil", txtTglAmbil);
        pasang(header, 2, 0, "Uang diterima", txtBayar);
        pasang(header, 2, 2, "Kembalian", lblKembali);
        Kartu kartuHeader = new Kartu(new BorderLayout(0, 8)).isi(18, 24, 16, 24);
        kartuHeader.add(Tema.judulKartu("Data Transaksi"), BorderLayout.NORTH);
        kartuHeader.add(header, BorderLayout.CENTER);

        JPanel input = new JPanel(new GridBagLayout());
        input.setOpaque(false);
        pasang(input, 0, 0, "Produk", cmbProduk);
        pasang(input, 0, 2, "Harga", txtHarga);
        pasang(input, 0, 4, "Stok", lblStok);
        pasang(input, 1, 0, "Jumlah", txtJumlah);
        JPanel tombolItem = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombolItem.setOpaque(false);
        tombolItem.add(btnHapusItem);
        tombolItem.add(btnTambahItem);
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 1;
        g.gridx = 2;
        g.gridwidth = 4;
        g.weightx = 1;
        g.insets = new Insets(8, 0, 0, 0);
        g.fill = GridBagConstraints.HORIZONTAL;
        input.add(tombolItem, g);
        Kartu kartuInput = new Kartu(new BorderLayout(0, 8)).isi(18, 24, 16, 24);
        kartuInput.add(Tema.judulKartu("Detail Item"), BorderLayout.NORTH);
        kartuInput.add(input, BorderLayout.CENTER);

        JPanel atas = new JPanel(new GridLayout(2, 1, 0, 14));
        atas.setOpaque(false);
        atas.add(kartuHeader);
        atas.add(kartuInput);

        // --- kartu daftar item + total + tombol
        tblDetail.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        kananiKolom(tblDetail, 0, 2, 3, 4);
        JScrollPane gulir = new JScrollPane(tblDetail);
        Tema.gayaTabel(gulir);
        Tema.tinggiTabel(gulir, tblDetail, 5);

        lblTotal.setFont(Tema.tebal(24f));
        lblTotal.setForeground(Tema.TEKS);
        JLabel judulTotal = new JLabel("TOTAL");
        judulTotal.setFont(Tema.semi(14f));
        judulTotal.setForeground(Tema.TEKS_REDUP);
        JPanel total = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        total.setOpaque(false);
        total.add(judulTotal);
        total.add(lblTotal);
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.add(btnReset);
        tombol.add(btnSimpan);
        btnSimpan.setPreferredSize(new Dimension(140, 42));
        btnReset.setPreferredSize(new Dimension(110, 42));
        JPanel kaki = new JPanel(new BorderLayout());
        kaki.setOpaque(false);
        kaki.add(total, BorderLayout.WEST);
        kaki.add(tombol, BorderLayout.EAST);

        Kartu kartuItem = new Kartu(new BorderLayout(0, 12)).isi(18, 24, 18, 24);
        kartuItem.add(Tema.judulKartu("Daftar Item"), BorderLayout.NORTH);
        kartuItem.add(gulir, BorderLayout.CENTER);
        kartuItem.add(kaki, BorderLayout.SOUTH);

        JPanel panel = halaman();
        panel.add(atas, BorderLayout.NORTH);
        panel.add(kartuItem, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatTabRiwayat() {
        JPanel cari = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        cari.setOpaque(false);
        cari.add(txtCariRiwayat);
        cari.add(cmbStatusRiwayat);
        cari.add(btnCariRiwayat);
        JPanel judulBaris = new JPanel(new BorderLayout());
        judulBaris.setOpaque(false);
        judulBaris.add(Tema.judulKartu(owner() ? "Riwayat Seluruh Transaksi" : "Riwayat Transaksi Saya"), BorderLayout.WEST);
        judulBaris.add(cari, BorderLayout.EAST);

        tblRiwayat.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        kananiKolom(tblRiwayat, 5);
        kananiKolom(tblRincian, 1, 2, 3);
        int[] lebar = {170, 105, 150, 90, 105, 120, 150};      // kolom nomor transaksi harus cukup lebar
        for (int i = 0; i < tblRiwayat.getColumnCount(); i++) {
            tblRiwayat.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        Tema.gayaTabel(gulirRiwayat);
        Tema.tinggiTabel(gulirRiwayat, tblRiwayat, 5);
        JScrollPane gulirRincian = new JScrollPane(tblRincian);
        Tema.gayaTabel(gulirRincian);
        Tema.tinggiTabel(gulirRincian, tblRincian, 3);

        JPanel rincian = new JPanel(new BorderLayout(0, 10));
        rincian.setOpaque(false);
        rincian.add(Tema.judulKartu("Rincian transaksi terpilih"), BorderLayout.NORTH);
        rincian.add(gulirRincian, BorderLayout.CENTER);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.add(btnStruk);
        tombol.add(btnBatalkan);
        tombol.add(btnSelesai);
        btnStruk.setEnabled(false);
        btnSelesai.setEnabled(false);
        btnBatalkan.setEnabled(false);

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        gulirRiwayat.setAlignmentX(Component.LEFT_ALIGNMENT);
        paginasiRiwayat.setAlignmentX(Component.LEFT_ALIGNMENT);
        rincian.setAlignmentX(Component.LEFT_ALIGNMENT);
        tombol.setAlignmentX(Component.LEFT_ALIGNMENT);
        isi.add(gulirRiwayat);
        isi.add(Box.createVerticalStrut(10));
        isi.add(paginasiRiwayat);
        isi.add(Box.createVerticalStrut(16));
        isi.add(rincian);
        isi.add(Box.createVerticalStrut(12));
        isi.add(tombol);

        Kartu kartu = new Kartu(new BorderLayout(0, 14)).isi(18, 24, 18, 24);
        kartu.add(judulBaris, BorderLayout.NORTH);
        kartu.add(isi, BorderLayout.CENTER);

        JPanel panel = halaman();
        panel.add(kartu, BorderLayout.NORTH);
        return panel;
    }

    private void pasang(JPanel panel, int baris, int kolom, String label, Component isi) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, kolom == 0 ? 0 : 18, 5, 14);
        g.anchor = GridBagConstraints.WEST;
        g.gridy = baris;
        g.gridx = kolom;
        JLabel l = Tema.labelIsian(label);
        l.setPreferredSize(new Dimension(kolom == 0 ? 100 : 90, l.getPreferredSize().height));
        panel.add(l, g);
        g.gridx = kolom + 1;
        g.weightx = 1;
        g.insets = new Insets(5, 0, 5, 0);
        g.fill = GridBagConstraints.HORIZONTAL;
        panel.add(isi, g);
    }

    private void kananiKolom(JTable tabel, int... indeks) {
        DefaultTableCellRenderer kanan = new DefaultTableCellRenderer();
        kanan.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i : indeks) {
            tabel.getColumnModel().getColumn(i).setCellRenderer(kanan);
        }
    }

    // ------------------------------------------------------------------ perilaku
    private void pasangEvent() {
        cmbStatus.addActionListener(e -> {
            boolean dipesan = "dipesan".equals(cmbStatus.getSelectedItem());
            txtTglAmbil.setEnabled(dipesan);
            if (!dipesan) {
                txtTglAmbil.setText("");
            }
            aturPembayaran();
        });
        cmbMetode.addActionListener(e -> aturPembayaran());
        txtBayar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { hitungKembalian(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { hitungKembalian(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { hitungKembalian(); }
        });
        cmbProduk.addActionListener(e -> tampilkanInfoProduk());
        btnTambahItem.addActionListener(e -> jalankan(this::tambahItem));
        btnHapusItem.addActionListener(e -> jalankan(this::hapusItem));
        btnSimpan.addActionListener(e -> jalankan(this::simpan));
        btnReset.addActionListener(e -> jalankan(this::reset));
        btnCariRiwayat.addActionListener(e -> jalankan(this::muatRiwayat));
        txtCariRiwayat.addActionListener(e -> jalankan(this::muatRiwayat));
        cmbStatusRiwayat.addActionListener(e -> jalankan(this::muatRiwayat));
        tblRiwayat.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                jalankan(this::tampilkanRincian);
            }
        });
        btnStruk.addActionListener(e -> jalankan(() -> cetakStruk(riwayatTerpilih())));
        btnSelesai.addActionListener(e -> jalankan(() -> ubahStatus("selesai")));
        btnBatalkan.addActionListener(e -> jalankan(() -> ubahStatus("batal")));
    }

    private void jalankan(Runnable aksi) {
        try {
            aksi.run();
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
        jalankan(() -> {
            if (!owner()) {
                muatProduk();                                 // stok produk bisa berubah sejak halaman dibuka terakhir
            }
            muatRiwayat();
        });
    }

    private void muatProduk() {
        cmbProduk.removeAllItems();
        Produk placeholder = new Produk();
        placeholder.setNamaProduk(PILIH_PRODUK);
        cmbProduk.addItem(placeholder);
        for (Produk p : produkDao.daftarAktifDenganStok()) {
            cmbProduk.addItem(p);
        }
    }

    private void tampilkanInfoProduk() {
        Produk p = (Produk) cmbProduk.getSelectedItem();
        if (p == null || p.getIdProduk() == 0) {
            lblStok.setText("0");
            txtHarga.setText("");
            return;
        }
        lblStok.setText(Format.angka(p.getStokSaatIni()) + " " + p.getSatuan());
        txtHarga.setText(p.getHargaJual().stripTrailingZeros().toPlainString());
    }

    private void tambahItem() {
        Produk p = (Produk) cmbProduk.getSelectedItem();
        if (p == null || p.getIdProduk() == 0) {
            throw new ValidationException("Pilih produk terlebih dahulu.", cmbProduk);
        }
        BigDecimal jumlah = Validator.angkaPositif(txtJumlah, "Jumlah");
        BigDecimal harga = p.getHargaJual();                  // harga selalu dari master produk

        PenjualanDetail ada = null;
        for (PenjualanDetail d : daftarItem) {
            if (d.getIdProduk() == p.getIdProduk()) {
                ada = d;
            }
        }
        BigDecimal sudah = ada == null ? BigDecimal.ZERO : ada.getJumlah();
        if (sudah.add(jumlah).compareTo(p.getStokSaatIni()) > 0) {
            throw new ValidationException("Stok " + p.getNamaProduk() + " tidak mencukupi. Tersedia "
                    + Format.angka(p.getStokSaatIni()) + " " + p.getSatuan() + ", sudah dipilih " + Format.angka(sudah) + ".", txtJumlah);
        }
        if (ada == null) {                                    // produk yang sama digabung menjadi satu baris
            ada = new PenjualanDetail();
            ada.setIdProduk(p.getIdProduk());
            ada.setNamaProduk(p.getNamaProduk());
            daftarItem.add(ada);
        }
        ada.setJumlah(sudah.add(jumlah));
        ada.setHargaSatuan(harga);
        tampilkanItem();
        cmbProduk.setSelectedIndex(0);
        txtJumlah.setText("");
        cmbProduk.requestFocusInWindow();
    }

    private void hapusItem() {
        int baris = tblDetail.getSelectedRow();
        if (baris < 0) {
            throw new ValidationException("Pilih baris item yang akan dihapus.", tblDetail);
        }
        daftarItem.remove(baris);
        tampilkanItem();
    }

    private void tampilkanItem() {
        modelDetail.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        int no = 1;
        for (PenjualanDetail d : daftarItem) {
            modelDetail.addRow(new Object[]{no++, d.getNamaProduk(), Format.angka(d.getJumlah()),
                    Format.rupiah(d.getHargaSatuan()), Format.rupiah(d.getSubtotal())});
            total = total.add(d.getSubtotal());
        }
        lblTotal.setText(Format.rupiah(total));
        hitungKembalian();
    }

    /** Uang diterima hanya diisi untuk pembayaran tunai pada transaksi yang langsung selesai. */
    private boolean bayarTunai() {
        return "tunai".equals(cmbMetode.getSelectedItem()) && "selesai".equals(cmbStatus.getSelectedItem());
    }

    private void aturPembayaran() {
        boolean aktif = bayarTunai();
        txtBayar.setEnabled(aktif);
        if (!aktif) {
            txtBayar.setText("");
        }
        hitungKembalian();
    }

    private BigDecimal totalItemSaatIni() {
        BigDecimal total = BigDecimal.ZERO;
        for (PenjualanDetail d : daftarItem) {
            total = total.add(d.getSubtotal());
        }
        return total;
    }

    private void hitungKembalian() {
        String teks = txtBayar.getText().trim().replace(',', '.');
        BigDecimal kembali = BigDecimal.ZERO;
        if (teks.matches("\\d{1,10}(\\.\\d{1,2})?")) {
            kembali = new BigDecimal(teks).subtract(totalItemSaatIni());
        }
        lblKembali.setText(Format.rupiah(kembali.signum() < 0 ? BigDecimal.ZERO : kembali));
    }

    private void simpan() {
        Penjualan p = new Penjualan();
        p.setTanggal(Validator.tanggal(txtTanggal, "Tanggal"));
        p.setNamaPembeli(Validator.opsionalMaks(txtPembeli, "Nama pembeli", 100));
        p.setMetodeBayar((String) cmbMetode.getSelectedItem());
        p.setStatus((String) cmbStatus.getSelectedItem());
        if ("dipesan".equals(p.getStatus())) {
            LocalDate ambil = Validator.tanggal(txtTglAmbil, "Tanggal ambil");
            if (ambil.isBefore(p.getTanggal())) {
                throw new ValidationException("Tanggal ambil tidak boleh sebelum tanggal transaksi.", txtTglAmbil);
            }
            p.setTanggalAmbil(ambil);
        }
        if (daftarItem.isEmpty()) {
            throw new ValidationException("Tambahkan minimal satu item sebelum menyimpan.", cmbProduk);
        }
        BigDecimal totalItem = BigDecimal.ZERO;
        for (PenjualanDetail d : daftarItem) {
            totalItem = totalItem.add(d.getSubtotal());
        }
        if (bayarTunai()) {                                   // tunai + selesai: uang diterima wajib dan tidak boleh kurang
            BigDecimal bayar = Validator.angkaNolAtauLebih(txtBayar, "Uang diterima");
            if (bayar.compareTo(totalItem) < 0) {
                throw new ValidationException("Uang yang diterima kurang dari total " + Format.rupiah(totalItem) + ".", txtBayar);
            }
            p.setJumlahBayar(bayar);
        } else if ("transfer".equals(p.getMetodeBayar()) && "selesai".equals(p.getStatus())) {
            p.setJumlahBayar(totalItem);                      // transfer lunas sebesar total
        }
        p.getDetail().addAll(daftarItem);
        p.setIdPengguna(Session.getPengguna().getIdPengguna());

        penjualanDao.simpan(p);                               // satu transaksi basis data: commit atau rollback
        String kembali = p.getJumlahBayar() != null && "tunai".equals(p.getMetodeBayar())
                ? "\nKembalian : " + Format.rupiah(p.getJumlahBayar().subtract(p.hitungTotalDetail())) : "";
        JOptionPane.showMessageDialog(this, "Transaksi berhasil disimpan.\nNo. transaksi : " + p.getNoTransaksi()
                + "\nTotal : " + Format.rupiah(p.hitungTotalDetail()) + kembali, "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        int cetak = JOptionPane.showConfirmDialog(this, "Cetak struk transaksi " + p.getNoTransaksi() + "?", "Struk",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (cetak == JOptionPane.YES_OPTION) {
            cetakStruk(p);
        }
        reset();
        muatRiwayat();
    }

    private void reset() {
        txtNoTransaksi.setText("(otomatis)");
        txtTanggal.setText(Format.tanggal(LocalDate.now()));
        txtPembeli.setText("");
        cmbMetode.setSelectedIndex(0);
        cmbStatus.setSelectedIndex(0);
        txtTglAmbil.setText("");
        txtTglAmbil.setEnabled(false);
        txtJumlah.setText("");
        txtBayar.setText("");
        daftarItem.clear();
        tampilkanItem();
        aturPembayaran();
        try {
            muatProduk();                                     // stok dimuat ulang agar sesuai kondisi terbaru
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan Data", JOptionPane.ERROR_MESSAGE);
        }
        cmbProduk.setSelectedIndex(0);
    }

    // ------------------------------------------------------------------ riwayat
    private void muatRiwayat() {
        String status = cmbStatusRiwayat.getSelectedIndex() <= 0 ? null : (String) cmbStatusRiwayat.getSelectedItem();
        Integer pemilik = owner() ? null : Session.getPengguna().getIdPengguna();   // petugas hanya melihat miliknya
        riwayatSemua = penjualanDao.cari(txtCariRiwayat.getText().trim(), status, pemilik);
        paginasiRiwayat.keAwal();
        isiRiwayat();
    }

    /** Mengisi tabel riwayat dengan data pada halaman aktif. */
    private void isiRiwayat() {
        tblRiwayat.clearSelection();
        riwayat = new ArrayList<>(paginasiRiwayat.potong(riwayatSemua));
        modelRiwayat.setRowCount(0);
        for (Penjualan p : riwayat) {
            Object[] baris = owner()
                    ? new Object[]{p.getNoTransaksi(), Format.tanggal(p.getTanggal()), p.getNamaPembeli() == null ? "" : p.getNamaPembeli(),
                        p.getMetodeBayar(), p.getStatus(), Format.rupiah(p.getTotal()), p.getNamaPetugas()}
                    : new Object[]{p.getNoTransaksi(), Format.tanggal(p.getTanggal()), p.getNamaPembeli() == null ? "" : p.getNamaPembeli(),
                        p.getMetodeBayar(), p.getStatus(), Format.rupiah(p.getTotal())};
            modelRiwayat.addRow(baris);
        }
        Tema.tinggiTabel(gulirRiwayat, tblRiwayat, Math.max(5, riwayat.size()));
        gulirRiwayat.revalidate();
        modelRincian.setRowCount(0);
        btnSelesai.setEnabled(false);
        btnBatalkan.setEnabled(false);
    }

    private Penjualan riwayatTerpilih() {
        int baris = tblRiwayat.getSelectedRow();
        return baris < 0 ? null : riwayat.get(baris);
    }

    private void tampilkanRincian() {
        Penjualan p = riwayatTerpilih();
        modelRincian.setRowCount(0);
        if (p == null) {
            btnSelesai.setEnabled(false);
            btnBatalkan.setEnabled(false);
            btnStruk.setEnabled(false);
            return;
        }
        btnStruk.setEnabled(true);
        for (PenjualanDetail d : penjualanDao.detailDari(p.getIdPenjualan())) {
            modelRincian.addRow(new Object[]{d.getNamaProduk(), Format.angka(d.getJumlah()),
                    Format.rupiah(d.getHargaSatuan()), Format.rupiah(d.getSubtotal())});
        }
        btnSelesai.setEnabled(!owner() && "dipesan".equals(p.getStatus()));
        btnBatalkan.setEnabled(!owner() && !"batal".equals(p.getStatus()));
    }

    private void cetakStruk(Penjualan p) {
        if (p == null) {
            throw new ValidationException("Pilih transaksi yang akan dicetak strukturnya.", tblRiwayat);
        }
        com.tapro.report.LaporanJasper.tampilkan(this, penjualanDao.dataStruk(p.getIdPenjualan()));
    }

    private void ubahStatus(String statusBaru) {
        Penjualan p = riwayatTerpilih();
        if (p == null) {
            throw new ValidationException("Pilih transaksi terlebih dahulu.", tblRiwayat);
        }
        int pilihan = JOptionPane.showConfirmDialog(this, "Ubah status " + p.getNoTransaksi() + " menjadi " + statusBaru + "?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }
        penjualanDao.ubahStatus(p.getIdPenjualan(), statusBaru);
        muatRiwayat();
        reset();
    }
}
