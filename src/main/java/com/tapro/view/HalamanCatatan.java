package com.tapro.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.tapro.dao.DaoException;
import com.tapro.ui.Ikon;
import com.tapro.ui.Kartu;
import com.tapro.ui.Paginasi;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Kerangka halaman pencatatan sederhana (Pembelian Bahan, Produk Rusak): kartu form di atas (hanya bila
 * pengguna boleh mencatat) dan kartu daftar dengan pencarian, filter tanggal, tabel, paginasi, dan tombol hapus.
 * Kelas ini tidak berisi SQL; semua akses data lewat DAO pada kelas turunan.
 */
public abstract class HalamanCatatan<T> extends JPanel implements Segarkan {

    private final boolean bolehCatat;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JScrollPane gulir;
    private final Paginasi paginasi;
    private final JTextField txtCari = new JTextField(16);
    private final JTextField txtDari = new JTextField(9);
    private final JTextField txtSampai = new JTextField(9);
    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnReset = new JButton("Reset");
    private final JButton btnCari = new JButton("Cari");
    private final JButton btnHapus = new JButton("Hapus Terpilih");
    private final JButton btnRincian = new JButton("Lihat Rincian");
    private final String judulForm;
    private final String judulDaftar;
    private List<T> semua = new ArrayList<>();
    private List<T> tampil = new ArrayList<>();

    protected HalamanCatatan(String nama, String judulForm, String judulDaftar, String[] kolom, boolean bolehCatat) {
        super(new BorderLayout());
        this.bolehCatat = bolehCatat;
        this.judulForm = judulForm;
        this.judulDaftar = judulDaftar;
        this.model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int baris, int kolomKe) {
                return false;
            }
        };
        this.tabel = new JTable(model);
        this.gulir = new JScrollPane(tabel);
        this.paginasi = new Paginasi(10, this::isiTabel);
        setBackground(Tema.LATAR);
        setName("halaman" + nama);
    }

    // ---------------- bagian yang diisi kelas turunan ----------------
    protected abstract JPanel buatPanelIsian();

    /** Membaca, memvalidasi, dan menyimpan lewat DAO (boleh melempar ValidationException/DaoException). */
    protected abstract void simpan();

    protected abstract void kosongkan();

    protected abstract List<T> muat(String kata, LocalDate dari, LocalDate sampai);

    protected abstract Object[] baris(T data);

    protected abstract void hapus(T data);

    /** Memuat ulang isi pilihan (stok, daftar bahan, dan sebagainya) saat halaman dibuka. */
    protected void muatPilihan() {
    }

    /** Teks rincian untuk baris terpilih; null (bawaan) berarti halaman ini tidak punya tombol rincian. */
    protected String rincian(T data) {
        return null;
    }

    protected boolean punyaRincian() {
        return false;
    }

    /** Indeks kolom angka (rata kanan). */
    protected int[] kolomKanan() {
        return new int[0];
    }

    // ---------------- penyusunan ----------------
    /** Dipanggil kelas turunan sebagai langkah terakhir pada constructor-nya. */
    protected final void mulai() {
        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(18, 28, 24, 28));

        if (bolehCatat) {
            JPanel panelIsian = buatPanelIsian();
            panelIsian.setOpaque(false);
            Tema.utama(btnSimpan);
            Tema.sekunder(btnReset);
            btnSimpan.setPreferredSize(new Dimension(130, 40));
            btnReset.setPreferredSize(new Dimension(110, 40));
            JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            tombol.setOpaque(false);
            tombol.add(btnReset);
            tombol.add(btnSimpan);
            Kartu form = new Kartu(new BorderLayout(0, 12)).isi(18, 24, 18, 24);
            form.add(Tema.judulKartu(judulForm), BorderLayout.NORTH);
            form.add(panelIsian, BorderLayout.CENTER);
            form.add(tombol, BorderLayout.SOUTH);
            form.setAlignmentX(Component.LEFT_ALIGNMENT);
            isi.add(form);
            isi.add(Box.createVerticalStrut(16));
        }

        txtCari.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari...");
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Ikon.SEARCH.ikon(17, Tema.TEKS_REDUP));
        txtDari.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "dd-MM-yyyy");
        txtSampai.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "dd-MM-yyyy");
        Tema.sekunder(btnCari);
        Tema.bahaya(btnHapus);
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filter.setOpaque(false);
        filter.add(txtCari);
        filter.add(Tema.labelIsian("Dari"));
        filter.add(txtDari);
        filter.add(Tema.labelIsian("s.d."));
        filter.add(txtSampai);
        filter.add(btnCari);
        JPanel atas = new JPanel(new BorderLayout());
        atas.setOpaque(false);
        atas.add(Tema.judulKartu(judulDaftar), BorderLayout.WEST);
        atas.add(filter, BorderLayout.EAST);

        DefaultTableCellRenderer kanan = new DefaultTableCellRenderer();
        kanan.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i : kolomKanan()) {
            tabel.getColumnModel().getColumn(i).setCellRenderer(kanan);
        }
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Tema.gayaTabel(gulir);
        Tema.tinggiTabel(gulir, tabel, 5);

        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);
        bawah.add(paginasi, BorderLayout.CENTER);
        JPanel tombolDaftar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombolDaftar.setOpaque(false);
        if (punyaRincian()) {
            Tema.sekunder(btnRincian);
            tombolDaftar.add(btnRincian);
        }
        if (bolehCatat) {
            tombolDaftar.add(btnHapus);
        }
        bawah.add(tombolDaftar, BorderLayout.EAST);
        JPanel tengah = new JPanel(new BorderLayout(0, 12));
        tengah.setOpaque(false);
        tengah.add(gulir, BorderLayout.NORTH);
        tengah.add(bawah, BorderLayout.SOUTH);
        JPanel tengahRata = new JPanel(new BorderLayout());
        tengahRata.setOpaque(false);
        tengahRata.add(tengah, BorderLayout.NORTH);

        Kartu daftar = new Kartu(new BorderLayout(0, 14)).isi(18, 24, 18, 24);
        daftar.add(atas, BorderLayout.NORTH);
        daftar.add(tengahRata, BorderLayout.CENTER);
        daftar.setAlignmentX(Component.LEFT_ALIGNMENT);
        isi.add(daftar);

        JPanel pembungkus = new JPanel(new BorderLayout());
        pembungkus.setOpaque(false);
        pembungkus.add(isi, BorderLayout.NORTH);
        add(pembungkus, BorderLayout.CENTER);

        btnSimpan.addActionListener(e -> jalankan(() -> {
            simpan();
            kosongkan();
            muatPilihan();
            muatData();
        }));
        btnReset.addActionListener(e -> jalankan(() -> {
            kosongkan();
            muatPilihan();
        }));
        btnCari.addActionListener(e -> jalankan(this::muatData));
        txtCari.addActionListener(e -> jalankan(this::muatData));
        btnHapus.addActionListener(e -> jalankan(this::hapusTerpilih));
        btnRincian.addActionListener(e -> jalankan(() -> {
            int i = tabel.getSelectedRow();
            if (i < 0) {
                throw new ValidationException("Pilih baris yang akan dilihat rinciannya.", tabel);
            }
            JTextArea area = new JTextArea(rincian(tampil.get(i)));
            area.setEditable(false);
            area.setFont(Tema.reguler(13.5f));
            JOptionPane.showMessageDialog(this, area, "Rincian", JOptionPane.INFORMATION_MESSAGE);
        }));
        kosongkanAman();
        jalankan(() -> {
            muatPilihan();
            muatData();
        });
    }

    private void kosongkanAman() {
        if (bolehCatat) {
            kosongkan();
        }
    }

    // ---------------- perilaku ----------------
    /** Tanggal opsional untuk filter: kosong berarti tanpa batas. */
    private LocalDate tanggalFilter(JTextField f, String label) {
        return f.getText().trim().isEmpty() ? null : Validator.tanggal(f, label);
    }

    protected final void muatData() {
        LocalDate dari = tanggalFilter(txtDari, "Tanggal awal");
        LocalDate sampai = tanggalFilter(txtSampai, "Tanggal akhir");
        if (dari != null && sampai != null && sampai.isBefore(dari)) {
            throw new ValidationException("Tanggal akhir tidak boleh sebelum tanggal awal.", txtSampai);
        }
        semua = muat(txtCari.getText().trim(), dari, sampai);
        paginasi.keAwal();
        isiTabel();
    }

    private void isiTabel() {
        tabel.clearSelection();
        tampil = new ArrayList<>(paginasi.potong(semua));
        model.setRowCount(0);
        for (T t : tampil) {
            model.addRow(baris(t));
        }
        Tema.tinggiTabel(gulir, tabel, Math.max(5, tampil.size()));
        gulir.revalidate();
    }

    private void hapusTerpilih() {
        int i = tabel.getSelectedRow();
        if (i < 0) {
            throw new ValidationException("Pilih baris yang akan dihapus.", tabel);
        }
        int ya = JOptionPane.showConfirmDialog(this, "Hapus data terpilih? Stok akan menyesuaikan.", "Konfirmasi",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ya == JOptionPane.YES_OPTION) {
            hapus(tampil.get(i));
            muatPilihan();
            muatData();
        }
    }

    protected final void jalankan(Runnable aksi) {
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
            muatPilihan();
            muatData();
        });
    }

    /** Menambah satu baris label + isian pada panel isian (dua kolom pasangan per baris). */
    protected static void pasang(JPanel panel, int baris, int kolom, String label, Component isi) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, kolom == 0 ? 0 : 18, 5, 14);
        g.anchor = GridBagConstraints.WEST;
        g.gridy = baris;
        g.gridx = kolom;
        JLabel l = Tema.labelIsian(label);
        l.setPreferredSize(new Dimension(110, l.getPreferredSize().height));
        panel.add(l, g);
        g.gridx = kolom + 1;
        g.weightx = 1;
        g.insets = new Insets(5, 0, 5, 0);
        g.fill = GridBagConstraints.HORIZONTAL;
        panel.add(isi, g);
    }
}
