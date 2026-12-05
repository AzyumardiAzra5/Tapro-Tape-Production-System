package com.tapro.view;

import com.tapro.dao.CrudDao;
import com.formdev.flatlaf.FlatClientProperties;
import com.tapro.dao.DaoException;
import com.tapro.ui.Ikon;
import com.tapro.ui.Kartu;
import com.tapro.ui.Paginasi;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.ValidationException;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Kerangka halaman data master (tata letak Gambar 6): isian dua kolom dengan tombol di bawahnya,
 * lalu pencarian, JTable, dan kontrol halaman, masing-masing dalam kartu putih. Form turunan hanya mengisi bagian yang berbeda
 * (isian, validasi, dan pemetaan data ke baris tabel), sehingga tidak ada kode yang berulang.
 * Kelas ini tidak berisi perintah SQL; seluruh akses data lewat {@link CrudDao}.
 */
public abstract class FrmMasterBase<T> extends JPanel implements Segarkan {

    private final CrudDao<T> dao;
    private final DefaultTableModel modelTabel;
    private final JTable tabel;
    private final JTextField txtCari = new JTextField(18);
    private final JComboBox<String> cmbFilter;
    private final JButton btnTambah = new JButton("Tambah");
    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnUbah = new JButton("Ubah");
    private final JButton btnHapus = new JButton("Hapus");
    private final JButton btnReset = new JButton("Reset");
    private final JButton btnCari = new JButton("Cari");
    private final String namaData;
    private final String judul;
    private final JScrollPane gulirTabel;
    private final Paginasi paginasi;
    private List<T> data = new ArrayList<>();      // seluruh hasil pencarian
    private List<T> tampilan = new ArrayList<>();  // bagian yang tampil pada halaman aktif
    private T terpilih;

    /**
     * @param judul   judul halaman
     * @param namaData nama data untuk pesan (misalnya "bahan baku")
     * @param dao     akses data
     * @param kolom   judul kolom tabel
     * @param filter  daftar penyaringan (elemen pertama = "Semua"); null bila tidak ada filter
     */
    protected FrmMasterBase(String judul, String namaData, CrudDao<T> dao, String[] kolom, String[] filter) {
        super(new BorderLayout());
        this.judul = judul;
        this.namaData = namaData;
        this.dao = dao;
        this.modelTabel = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int baris, int kolomKe) {
                return false;
            }
        };
        this.tabel = new JTable(modelTabel);
        this.gulirTabel = new JScrollPane(tabel);
        this.paginasi = new Paginasi(10, this::isiTabel);
        this.cmbFilter = filter == null ? null : new JComboBox<>(filter);
        setBackground(Tema.LATAR);
        setName("halaman" + judul.replace(" ", ""));
    }

    // ---------------- bagian yang diisi form turunan ----------------
    /** Panel isian (label dan kolom). */
    protected abstract JPanel buatPanelIsian();

    /** Membaca dan memvalidasi isian. {@code lama} null saat menambah, berisi data terpilih saat mengubah. */
    protected abstract T bacaForm(T lama);

    protected abstract void isiForm(T data);

    protected abstract void kosongkanForm();

    protected abstract Object[] baris(T data);

    protected abstract int idDari(T data);

    /** Komponen yang menerima fokus saat form dikosongkan. */
    protected abstract Component fokusAwal();

    /** Pemeriksaan tambahan sebelum menghapus; lempar ValidationException bila tidak boleh. */
    protected void periksaSebelumHapus(T data) {
        // bawaan: tidak ada pembatasan tambahan
    }

    // ---------------- penyusunan tampilan ----------------
    /** Dipanggil oleh form turunan sebagai langkah terakhir pada constructor-nya. */
    protected final void mulai() {
        // --- kartu form: isian dua kolom (menyamping), tombol di bawah
        JPanel isian = buatPanelIsian();
        isian.setOpaque(false);

        Tema.sekunder(btnTambah);
        Tema.utama(btnSimpan);
        Tema.sekunder(btnUbah);
        Tema.bahaya(btnHapus);
        Tema.sekunder(btnReset);
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        for (JButton b : new JButton[]{btnSimpan, btnTambah, btnUbah, btnHapus, btnReset}) {
            b.setPreferredSize(new Dimension(112, 40));
            tombol.add(b);
        }

        Kartu kartuForm = new Kartu(new BorderLayout(0, 12)).isi(18, 24, 18, 24);
        kartuForm.add(Tema.judulKartu("Form " + namaData.substring(0, 1).toUpperCase() + namaData.substring(1)), BorderLayout.NORTH);
        kartuForm.add(isian, BorderLayout.CENTER);
        kartuForm.add(tombol, BorderLayout.SOUTH);

        // --- kartu tabel: pencarian di atas, tabel dan kontrol halaman di bawahnya
        txtCari.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari " + namaData + "...");
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Ikon.SEARCH.ikon(17, Tema.TEKS_REDUP));
        txtCari.setColumns(20);
        Tema.sekunder(btnCari);
        JPanel cari = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        cari.setOpaque(false);
        cari.add(txtCari);
        if (cmbFilter != null) {
            cari.add(cmbFilter);
        }
        cari.add(btnCari);
        JPanel cariWadah = new JPanel(new BorderLayout());
        cariWadah.setOpaque(false);
        cariWadah.add(Tema.judulKartu("Daftar " + namaData.substring(0, 1).toUpperCase() + namaData.substring(1)), BorderLayout.WEST);
        cariWadah.add(cari, BorderLayout.EAST);

        Tema.gayaTabel(gulirTabel);
        Tema.tinggiTabel(gulirTabel, tabel, 5);
        JPanel tabelDanHalaman = new JPanel(new BorderLayout(0, 12));
        tabelDanHalaman.setOpaque(false);
        tabelDanHalaman.add(gulirTabel, BorderLayout.NORTH);
        tabelDanHalaman.add(paginasi, BorderLayout.SOUTH);
        JPanel rata = new JPanel(new BorderLayout());
        rata.setOpaque(false);
        rata.add(tabelDanHalaman, BorderLayout.NORTH);

        Kartu kartuTabel = new Kartu(new BorderLayout(0, 14)).isi(18, 24, 18, 24);
        kartuTabel.add(cariWadah, BorderLayout.NORTH);
        kartuTabel.add(rata, BorderLayout.CENTER);

        JPanel halaman = new JPanel(new BorderLayout(0, 16));
        halaman.setOpaque(false);
        halaman.setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));
        halaman.add(kartuForm, BorderLayout.NORTH);
        halaman.add(kartuTabel, BorderLayout.CENTER);
        add(halaman, BorderLayout.CENTER);

        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setFillsViewportHeight(true);

        txtCari.setName("txtCari");
        btnTambah.setName("btnTambah");
        btnSimpan.setName("btnSimpan");
        btnUbah.setName("btnUbah");
        btnHapus.setName("btnHapus");
        btnReset.setName("btnReset");
        btnCari.setName("btnCari");
        tabel.setName("tblData");
        if (cmbFilter != null) {
            cmbFilter.setName("cmbFilter");
        }

        btnTambah.addActionListener(e -> mulaiBaru());
        btnSimpan.addActionListener(e -> jalankan(this::simpan));
        btnUbah.addActionListener(e -> jalankan(this::ubah));
        btnHapus.addActionListener(e -> jalankan(this::hapus));
        btnReset.addActionListener(e -> jalankan(this::reset));
        btnCari.addActionListener(e -> jalankan(this::muatData));
        txtCari.addActionListener(e -> jalankan(this::muatData));
        if (cmbFilter != null) {
            cmbFilter.addActionListener(e -> jalankan(this::muatData));
        }
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                pilihBaris();
            }
        });

        mulaiBaru();
        jalankan(this::muatData);
    }

    /** Menjajarkan kolom angka ke tengah (seluruh isi tabel rata tengah). */
    protected final void kolomKanan(int... indeks) {
        DefaultTableCellRenderer kanan = new DefaultTableCellRenderer();
        kanan.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i : indeks) {
            tabel.getColumnModel().getColumn(i).setCellRenderer(kanan);
        }
    }

    /**
     * Menyembunyikan satu kolom dari tampilan (datanya tetap ada di model). Dipanggil PALING AKHIR di konstruktor
     * turunan, setelah {@link #kolomKanan} dan {@link #kolomStatus}, karena indeks kolom tampilan bergeser setelahnya.
     */
    protected final void sembunyikanKolom(int indeksModel) {
        javax.swing.table.TableColumnModel kolom = tabel.getColumnModel();
        kolom.removeColumn(kolom.getColumn(tabel.convertColumnIndexToView(indeksModel)));
    }

    /** Menampilkan kolom status sebagai lencana berwarna. */
    protected final void kolomStatus(int... indeks) {
        for (int i : indeks) {
            tabel.getColumnModel().getColumn(i).setCellRenderer(new com.tapro.ui.LencanaStatus());
        }
    }

    /**
     * Menambah satu isian pada panel GridBagLayout. Isian disusun dua kolom (menyamping):
     * nomor genap di kolom kiri, nomor ganjil di kolom kanan, sehingga form tidak memanjang ke bawah.
     */
    protected static void tambahBaris(JPanel panel, int baris, String label, Component isi) {
        int kolom = (baris % 2) * 2;
        int y = baris / 2;
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.gridy = y;
        g.gridx = kolom;
        g.insets = new Insets(5, kolom == 0 ? 0 : 28, 5, 14);
        JLabel l = Tema.labelIsian(label);
        l.setPreferredSize(new Dimension(118, l.getPreferredSize().height));
        panel.add(l, g);
        g.gridx = kolom + 1;
        g.weightx = 1;
        g.insets = new Insets(5, 0, 5, 0);
        g.fill = GridBagConstraints.HORIZONTAL;
        panel.add(isi, g);
    }

    // ---------------- perilaku ----------------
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

    private String filterTerpilih() {
        if (cmbFilter == null || cmbFilter.getSelectedIndex() <= 0) {
            return null;
        }
        return (String) cmbFilter.getSelectedItem();
    }

    @Override
    public void segarkan() {
        jalankan(this::muatData);
    }

    protected final void muatData() {
        lepasPilihan();                         // pilihan lama tidak berlaku lagi setelah data dimuat ulang
        data = dao.cari(txtCari.getText().trim(), filterTerpilih());
        paginasi.keAwal();
        isiTabel();
    }

    /** Mengisi JTable dengan data pada halaman aktif saja. */
    private void isiTabel() {
        lepasPilihan();
        tampilan = new ArrayList<>(paginasi.potong(data));
        modelTabel.setRowCount(0);
        for (T t : tampilan) {
            modelTabel.addRow(baris(t));
        }
        Tema.tinggiTabel(gulirTabel, tabel, Math.max(5, tampilan.size()));
        gulirTabel.revalidate();
    }

    private void lepasPilihan() {
        tabel.clearSelection();
        if (terpilih != null) {
            terpilih = null;
            kosongkanForm();
            aturTombol();
        }
    }

    private void pilihBaris() {
        int posisi = tabel.getSelectedRow();
        if (posisi < 0 || posisi >= tampilan.size()) {
            return;
        }
        terpilih = tampilan.get(posisi);
        isiForm(terpilih);
        aturTombol();
    }

    private void mulaiBaru() {
        terpilih = null;
        tabel.clearSelection();
        kosongkanForm();
        aturTombol();
        fokusAwal().requestFocusInWindow();
    }

    private void aturTombol() {
        boolean adaPilihan = terpilih != null;
        btnSimpan.setEnabled(!adaPilihan);
        btnUbah.setEnabled(adaPilihan);
        btnHapus.setEnabled(adaPilihan);
    }

    private void simpan() {
        T baru = bacaForm(null);
        dao.tambah(baru);
        JOptionPane.showMessageDialog(this, "Data " + namaData + " berhasil ditambahkan.", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        muatData();
        mulaiBaru();
    }

    private void ubah() {
        T hasil = bacaForm(terpilih);
        dao.ubah(hasil);
        JOptionPane.showMessageDialog(this, "Data " + namaData + " berhasil diubah.", "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        muatData();
        mulaiBaru();
    }

    private void hapus() {
        periksaSebelumHapus(terpilih);
        int pilihan = JOptionPane.showConfirmDialog(this, "Hapus data " + namaData + " yang dipilih?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }
        dao.hapus(idDari(terpilih));
        muatData();
        mulaiBaru();
    }

    private void reset() {
        txtCari.setText("");
        if (cmbFilter != null) {
            cmbFilter.setSelectedIndex(0);
        }
        mulaiBaru();
        muatData();
    }
}
