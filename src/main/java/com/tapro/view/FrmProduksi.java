package com.tapro.view;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.dao.BahanBakuDao;
import com.tapro.dao.ProdukDao;
import com.tapro.dao.ProduksiDao;
import com.tapro.model.BahanBaku;
import com.tapro.model.BiayaProduksi;
import com.tapro.model.Produk;
import com.tapro.model.Produksi;
import com.tapro.model.ProduksiBahan;
import com.tapro.ui.Tema;
import com.tapro.util.Format;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * Produksi: satu batch memakai beberapa bahan baku (stok bahan berkurang), mencatat biaya lain, dan
 * menambah stok produk jadi. Petugas mencatat; Owner memantau riwayat dan biaya per batch.
 */
public class FrmProduksi extends HalamanCatatan<Produksi> {

    private final ProduksiDao dao = new ProduksiDao();
    private final JTextField txtTanggal = new JTextField(10);
    private final JComboBox<Pilihan> cmbProduk = new JComboBox<>();
    private final JTextField txtHasil = new JTextField(10);
    private final JTextField txtCatatan = new JTextField(24);
    // bahan
    private final JComboBox<Pilihan> cmbBahan = new JComboBox<>();
    private final JTextField txtJumlahBahan = new JTextField(8);
    private final JLabel lblInfoBahan = new JLabel("-");
    private final List<ProduksiBahan> daftarBahan = new ArrayList<>();
    private final DefaultTableModel modelBahan = tabelBaca("Bahan", "Jumlah", "Harga rata-rata", "Subtotal");
    private final JTable tblBahan = new JTable(modelBahan);
    // biaya
    private final JTextField txtJenisBiaya = new JTextField(12);
    private final JTextField txtJumlahBiaya = new JTextField(10);
    private final List<BiayaProduksi> daftarBiaya = new ArrayList<>();
    private final DefaultTableModel modelBiaya = tabelBaca("Jenis biaya", "Jumlah");
    private final JTable tblBiaya = new JTable(modelBiaya);
    private final JLabel lblEstimasi = new JLabel("Estimasi biaya: Rp 0");
    private final Map<Integer, BahanBaku> infoBahan = new HashMap<>();
    private final Map<Integer, BigDecimal> hargaBahan = new HashMap<>();

    public FrmProduksi() {
        super("Produksi", "Catat Produksi", "Riwayat Produksi dan Biaya",
                new String[]{"Kode", "Tanggal", "Produk", "Hasil", "Biaya Bahan", "Biaya Lain", "Total Biaya", "Biaya / Unit"},
                Otorisasi.boleh(Izin.PRODUKSI_CATAT));
        txtTanggal.setName("txtTanggal");
        cmbProduk.setName("cmbProduk");
        txtHasil.setName("txtHasil");
        cmbBahan.setName("cmbBahan");
        txtJumlahBahan.setName("txtJumlahBahan");
        tblBahan.setName("tblBahan");
        tblBiaya.setName("tblBiaya");
        txtJenisBiaya.setName("txtJenisBiaya");
        txtJumlahBiaya.setName("txtJumlahBiaya");
        mulai();
    }

    private static DefaultTableModel tabelBaca(String... kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    @Override
    protected boolean punyaRincian() {
        return true;
    }

    @Override
    protected int[] kolomKanan() {
        return new int[]{3, 4, 5, 6, 7};
    }

    // ------------------------------------------------------------------ form
    @Override
    protected JPanel buatPanelIsian() {
        JPanel atas = new JPanel(new GridBagLayout());
        atas.setOpaque(false);
        pasang(atas, 0, 0, "Tanggal", txtTanggal);
        pasang(atas, 0, 2, "Produk dihasilkan", cmbProduk);
        pasang(atas, 1, 0, "Jumlah hasil", txtHasil);
        pasang(atas, 1, 2, "Catatan", txtCatatan);

        // --- bahan
        JButton btnTambahBahan = Tema.sekunder(new JButton("Tambah Bahan"));
        JButton btnHapusBahan = Tema.bahaya(new JButton("Hapus Bahan"));
        btnTambahBahan.setName("btnTambahBahan");
        JPanel inBahan = new JPanel(new GridBagLayout());
        inBahan.setOpaque(false);
        pasang(inBahan, 0, 0, "Bahan baku", cmbBahan);
        pasang(inBahan, 0, 2, "Jumlah dipakai", txtJumlahBahan);
        pasang(inBahan, 1, 0, "Stok / harga", lblInfoBahan);
        JPanel tombolBahan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombolBahan.setOpaque(false);
        tombolBahan.add(btnHapusBahan);
        tombolBahan.add(btnTambahBahan);
        Tema.gayaTabel(gulirTabel(tblBahan));
        // --- biaya
        JButton btnTambahBiaya = Tema.sekunder(new JButton("Tambah Biaya"));
        JButton btnHapusBiaya = Tema.bahaya(new JButton("Hapus Biaya"));
        btnTambahBiaya.setName("btnTambahBiaya");
        JPanel inBiaya = new JPanel(new GridBagLayout());
        inBiaya.setOpaque(false);
        pasang(inBiaya, 0, 0, "Jenis biaya", txtJenisBiaya);
        pasang(inBiaya, 0, 2, "Jumlah (Rp)", txtJumlahBiaya);
        JPanel tombolBiaya = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombolBiaya.setOpaque(false);
        tombolBiaya.add(btnHapusBiaya);
        tombolBiaya.add(btnTambahBiaya);
        txtJenisBiaya.putClientProperty(com.formdev.flatlaf.FlatClientProperties.PLACEHOLDER_TEXT, "Gas, tenaga kerja, ...");

        lblEstimasi.setFont(Tema.semi(14f));

        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[]{atas, subjudul("Bahan baku yang dipakai"), inBahan, tombolBahan,
                gulirTabel(tblBahan), subjudul("Biaya lain (opsional)"), inBiaya, tombolBiaya, gulirTabel(tblBiaya), lblEstimasi}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(c);
            p.add(Box.createVerticalStrut(6));
        }
        // gaya & event
        for (JTable t : new JTable[]{tblBahan, tblBiaya}) {
            t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            JScrollPane sp = gulirTabel(t);
            Tema.gayaTabel(sp);
            Tema.tinggiTabel(sp, t, 3);
        }
        cmbBahan.addActionListener(e -> tampilkanInfoBahan());
        btnTambahBahan.addActionListener(e -> jalankan(this::tambahBahan));
        btnHapusBahan.addActionListener(e -> jalankan(() -> hapusBaris(tblBahan, daftarBahan.size(), i -> daftarBahan.remove(i))));
        btnTambahBiaya.addActionListener(e -> jalankan(this::tambahBiaya));
        btnHapusBiaya.addActionListener(e -> jalankan(() -> hapusBaris(tblBiaya, daftarBiaya.size(), i -> daftarBiaya.remove(i))));
        txtHasil.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                tampilkanDaftar();
            }
        });
        return p;
    }

    private final Map<JTable, JScrollPane> gulirDari = new HashMap<>();

    private JScrollPane gulirTabel(JTable t) {
        return gulirDari.computeIfAbsent(t, JScrollPane::new);
    }

    private static JLabel subjudul(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(Tema.semi(14f));
        l.setBorder(BorderFactory.createEmptyBorder(8, 0, 2, 0));
        return l;
    }

    private void hapusBaris(JTable tabel, int jumlah, java.util.function.IntConsumer hapus) {
        int i = tabel.getSelectedRow();
        if (i < 0 || i >= jumlah) {
            throw new ValidationException("Pilih baris yang akan dihapus.", tabel);
        }
        hapus.accept(i);
        tampilkanDaftar();
    }

    @Override
    protected void muatPilihan() {
        if (!Otorisasi.boleh(Izin.PRODUKSI_CATAT)) {
            return;
        }
        Pilihan produkDulu = (Pilihan) cmbProduk.getSelectedItem();
        cmbProduk.removeAllItems();
        cmbProduk.addItem(new Pilihan(0, "-- Pilih Produk --"));
        for (Produk p : new ProdukDao().daftarAktifDenganStok()) {
            cmbProduk.addItem(new Pilihan(p.getIdProduk(), p.getNamaProduk() + " (" + p.getSatuan() + ")"));
        }
        if (produkDulu != null && produkDulu.id() != 0) {
            for (int i = 0; i < cmbProduk.getItemCount(); i++) {
                if (cmbProduk.getItemAt(i).id() == produkDulu.id()) {
                    cmbProduk.setSelectedIndex(i);
                }
            }
        }
        infoBahan.clear();
        hargaBahan.clear();
        cmbBahan.removeAllItems();
        cmbBahan.addItem(new Pilihan(0, "-- Pilih Bahan --"));
        for (BahanBaku b : new BahanBakuDao().cari("", null)) {
            infoBahan.put(b.getIdBahan(), b);
            hargaBahan.put(b.getIdBahan(), dao.hargaRataRata(b.getIdBahan()));
            cmbBahan.addItem(new Pilihan(b.getIdBahan(), b.getNamaBahan() + " (" + b.getSatuan() + ")"));
        }
        tampilkanDaftar();
    }

    private void tampilkanInfoBahan() {
        Pilihan pl = (Pilihan) cmbBahan.getSelectedItem();
        if (pl == null || pl.id() == 0 || !infoBahan.containsKey(pl.id())) {
            lblInfoBahan.setText("-");
            return;
        }
        BahanBaku b = infoBahan.get(pl.id());
        lblInfoBahan.setText("Stok " + Format.angka(b.getStokSaatIni()) + " " + b.getSatuan()
                + "  |  harga rata-rata " + Format.rupiah(hargaBahan.getOrDefault(pl.id(), BigDecimal.ZERO)));
    }

    private void tambahBahan() {
        Validator.pilih(cmbBahan, "Pilih bahan baku.");
        int id = ((Pilihan) cmbBahan.getSelectedItem()).id();
        BigDecimal jumlah = Validator.angkaPositif(txtJumlahBahan, "Jumlah dipakai");
        BahanBaku b = infoBahan.get(id);
        for (ProduksiBahan x : daftarBahan) {
            if (x.idBahan() == id) {
                throw new ValidationException("Bahan " + b.getNamaBahan() + " sudah ada di daftar. Hapus dulu bila ingin mengubah jumlahnya.", cmbBahan);
            }
        }
        if (jumlah.compareTo(b.getStokSaatIni()) > 0) {
            throw new ValidationException("Stok " + b.getNamaBahan() + " tidak mencukupi. Tersedia "
                    + Format.angka(b.getStokSaatIni()) + " " + b.getSatuan() + ".", txtJumlahBahan);
        }
        daftarBahan.add(new ProduksiBahan(id, b.getNamaBahan(), b.getSatuan(), jumlah, hargaBahan.getOrDefault(id, BigDecimal.ZERO)));
        txtJumlahBahan.setText("");
        cmbBahan.setSelectedIndex(0);
        tampilkanDaftar();
    }

    private void tambahBiaya() {
        String jenis = Validator.wajibMaks(txtJenisBiaya, "Jenis biaya", 50);
        BigDecimal jumlah = Validator.angkaNolAtauLebih(txtJumlahBiaya, "Jumlah biaya");
        daftarBiaya.add(new BiayaProduksi(jenis, jumlah, null));
        txtJenisBiaya.setText("");
        txtJumlahBiaya.setText("");
        tampilkanDaftar();
    }

    private void tampilkanDaftar() {
        modelBahan.setRowCount(0);
        BigDecimal biayaBahan = BigDecimal.ZERO;
        for (ProduksiBahan b : daftarBahan) {
            modelBahan.addRow(new Object[]{b.namaBahan(), Format.angka(b.jumlahDipakai()) + " " + b.satuan(),
                    Format.rupiah(b.hargaSatuan()), Format.rupiah(b.subtotal())});
            biayaBahan = biayaBahan.add(b.subtotal());
        }
        modelBiaya.setRowCount(0);
        BigDecimal biayaLain = BigDecimal.ZERO;
        for (BiayaProduksi b : daftarBiaya) {
            modelBiaya.addRow(new Object[]{b.jenis(), Format.rupiah(b.jumlah())});
            biayaLain = biayaLain.add(b.jumlah());
        }
        BigDecimal total = biayaBahan.add(biayaLain);
        String perUnit = "";
        try {
            BigDecimal hasil = new BigDecimal(txtHasil.getText().trim().replace(',', '.'));
            if (hasil.signum() > 0) {
                perUnit = "   |   per unit " + Format.rupiah(total.divide(hasil, 0, RoundingMode.HALF_UP));
            }
        } catch (NumberFormatException e) {
            // jumlah hasil belum diisi: biaya per unit belum dapat dihitung
        }
        lblEstimasi.setText("Estimasi biaya: bahan " + Format.rupiah(biayaBahan) + " + lain " + Format.rupiah(biayaLain)
                + " = " + Format.rupiah(total) + perUnit);
    }

    @Override
    protected void simpan() {
        LocalDate tgl = Validator.tanggal(txtTanggal, "Tanggal");
        if (tgl.isAfter(LocalDate.now())) {
            throw new ValidationException("Tanggal produksi tidak boleh di masa depan.", txtTanggal);
        }
        Validator.pilih(cmbProduk, "Pilih produk yang dihasilkan.");
        BigDecimal hasil = Validator.angkaPositif(txtHasil, "Jumlah hasil");
        String catatan = Validator.opsionalMaks(txtCatatan, "Catatan", 255);
        if (daftarBahan.isEmpty()) {
            throw new ValidationException("Tambahkan minimal satu bahan baku yang dipakai.", cmbBahan);
        }
        String kode = dao.simpan(tgl, ((Pilihan) cmbProduk.getSelectedItem()).id(), hasil, catatan,
                new ArrayList<>(daftarBahan), new ArrayList<>(daftarBiaya));
        JOptionPane.showMessageDialog(this, "Produksi berhasil dicatat.\nKode : " + kode
                + "\nStok bahan berkurang dan stok produk bertambah.", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    protected void kosongkan() {
        txtTanggal.setText(Format.tanggal(LocalDate.now()));
        if (cmbProduk.getItemCount() > 0) {
            cmbProduk.setSelectedIndex(0);
        }
        txtHasil.setText("");
        txtCatatan.setText("");
        txtJumlahBahan.setText("");
        txtJenisBiaya.setText("");
        txtJumlahBiaya.setText("");
        daftarBahan.clear();
        daftarBiaya.clear();
        tampilkanDaftar();
    }

    // ------------------------------------------------------------------ daftar
    @Override
    protected List<Produksi> muat(String kata, LocalDate dari, LocalDate sampai) {
        return dao.cari(kata, dari, sampai);
    }

    @Override
    protected Object[] baris(Produksi p) {
        return new Object[]{p.kode(), Format.tanggal(p.tanggal()), p.namaProduk(), Format.angka(p.jumlahHasil()) + " " + p.satuan(),
                Format.rupiah(p.biayaBahan()), Format.rupiah(p.biayaLain()), Format.rupiah(p.totalBiaya()), Format.rupiah(p.biayaPerUnit())};
    }

    @Override
    protected String rincian(Produksi p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.kode()).append("  -  ").append(p.namaProduk()).append(" x ").append(Format.angka(p.jumlahHasil()))
                .append(' ').append(p.satuan()).append("\nTanggal: ").append(Format.tanggal(p.tanggal()))
                .append("   Dicatat oleh: ").append(p.namaPetugas()).append("\n\nBahan dipakai:\n");
        for (ProduksiBahan b : dao.bahanDari(p.id())) {
            sb.append("  - ").append(b.namaBahan()).append(": ").append(Format.angka(b.jumlahDipakai())).append(' ')
                    .append(b.satuan()).append(" @ ").append(Format.rupiah(b.hargaSatuan())).append(" = ")
                    .append(Format.rupiah(b.subtotal())).append('\n');
        }
        List<BiayaProduksi> biaya = dao.biayaDari(p.id());
        sb.append("\nBiaya lain:").append(biaya.isEmpty() ? " -\n" : "\n");
        for (BiayaProduksi b : biaya) {
            sb.append("  - ").append(b.jenis()).append(": ").append(Format.rupiah(b.jumlah())).append('\n');
        }
        sb.append("\nTotal biaya: ").append(Format.rupiah(p.totalBiaya())).append("   (").append(Format.rupiah(p.biayaPerUnit())).append(" / unit)");
        if (p.catatan() != null) {
            sb.append("\nCatatan: ").append(p.catatan());
        }
        return sb.toString();
    }

    @Override
    protected void hapus(Produksi p) {
        dao.hapus(p.id());
    }
}
