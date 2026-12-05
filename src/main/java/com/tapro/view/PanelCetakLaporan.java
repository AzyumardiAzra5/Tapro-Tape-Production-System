package com.tapro.view;

import com.tapro.auth.Izin;
import com.tapro.auth.Otorisasi;
import com.tapro.dao.DaoException;
import com.tapro.dao.LaporanDao;
import com.tapro.model.DataLaporan;
import com.tapro.report.LaporanJasper;
import com.tapro.ui.Kartu;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.Format;
import com.tapro.util.ValidationException;
import com.tapro.util.Validator;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;

/**
 * Menu Laporan: delapan laporan JasperReports. Laporan yang tampil mengikuti izin peran yang masuk (lihat auth/Izin);
 * DAO memeriksa izin yang sama saat data diminta. Setiap laporan dapat dipratinjau dan diekspor ke PDF atau Excel (.xlsx).
 *
 * <pre>
 *  No  Laporan                       Jenis                   Owner  Admin IT  Petugas
 *  1   Data Master Produk            master                    v       v
 *  2   Penjualan Periode             transaksi ber-parameter   v (semua)       v (miliknya)
 *  3   Rekap Penjualan per Produk    rekap bergrafik           v
 *  4   Stok Bahan Baku               master                    v       v        v
 *  5   Pembelian Bahan Periode       transaksi ber-parameter   v
 *  6   Produksi dan Biaya Periode    transaksi ber-parameter   v
 *  7   Kinerja Usaha                 rekap bergrafik           v
 *  8   Penjualan Harian              ber-parameter tanggal     v
 * </pre>
 */
public class PanelCetakLaporan extends JPanel implements Segarkan {

    /** Definisi satu laporan pada menu. */
    private record Def(int no, String judul, String keterangan, Izin izin, boolean periode, boolean harian, Supplier<DataLaporan> sumber) {

        Def(int no, String judul, String keterangan, Izin izin, boolean periode, Supplier<DataLaporan> sumber) {
            this(no, judul, keterangan, izin, periode, false, sumber);
        }
    }

    private final LaporanDao dao = new LaporanDao();
    private final JTextField txtDari = new JTextField(9);
    private final JTextField txtSampai = new JTextField(9);
    private final JTextField txtHari = new JTextField(9);

    public PanelCetakLaporan() {
        super(new BorderLayout());
        setBackground(Tema.LATAR);
        setName("halamanLaporan");
        LocalDate hariIni = LocalDate.now();
        txtDari.setText(Format.tanggal(hariIni.withDayOfMonth(1)));
        txtSampai.setText(Format.tanggal(hariIni));
        txtHari.setText(Format.tanggal(hariIni));
        txtHari.setName("txtJasperHari");
        txtDari.setName("txtJasperDari");
        txtSampai.setName("txtJasperSampai");

        List<Def> semua = List.of(
                new Def(1, "Data Master Produk", "Daftar produk, harga jual, dan stok saat ini.", Izin.LAPORAN_MASTER_PRODUK, false, dao::masterProduk),
                new Def(2, "Penjualan Periode", "Transaksi penjualan pada periode terpilih beserta total pendapatan."
                        + (Otorisasi.boleh(Izin.PENJUALAN_CATAT) ? " Hanya transaksi milik Anda." : ""),
                        Izin.LAPORAN_PENJUALAN, true, () -> dao.penjualanPeriode(dari(), sampai())),
                new Def(3, "Rekap Penjualan per Produk (bergrafik)", "Jumlah dan nilai penjualan per produk beserta grafik batang.",
                        Izin.LAPORAN_REKAP_PENJUALAN, true, () -> dao.rekapPenjualanProduk(dari(), sampai())),
                new Def(4, "Stok Bahan Baku", "Posisi stok bahan baku; bahan yang menipis ditandai.", Izin.LAPORAN_STOK_BAHAN, false, dao::stokBahan),
                new Def(5, "Pembelian Bahan Periode", "Pembelian bahan baku pada periode terpilih beserta total.",
                        Izin.LAPORAN_PEMBELIAN, true, () -> dao.pembelianPeriode(dari(), sampai())),
                new Def(6, "Produksi dan Biaya Periode", "Batch produksi, biaya bahan, biaya lain, dan biaya per unit.",
                        Izin.LAPORAN_PRODUKSI, true, () -> dao.produksiBiaya(dari(), sampai())),
                new Def(7, "Kinerja Usaha (bergrafik)", "Perbandingan pendapatan penjualan, pembelian bahan, dan biaya produksi.",
                        Izin.LAPORAN_KINERJA, true, () -> dao.kinerjaUsaha(dari(), sampai())),
                new Def(8, "Penjualan Harian", "Harga, stok awal, terjual, stok akhir, dan pendapatan per produk pada satu tanggal (isi kolom tanggal harian).",
                        Izin.LAPORAN_PENJUALAN_HARIAN, false, true, () -> dao.penjualanHarian(hari())));

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(18, 28, 24, 28));

        List<Def> boleh = semua.stream().filter(d -> Otorisasi.boleh(d.izin())).toList();
        if (boleh.stream().anyMatch(d -> d.periode() || d.harian())) {
            JPanel periode = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            periode.setOpaque(false);
            periode.add(Tema.labelIsian("Periode (untuk laporan bertanda periode):"));
            periode.add(txtDari);
            periode.add(Tema.labelIsian("s.d."));
            periode.add(txtSampai);
            if (boleh.stream().anyMatch(Def::harian)) {
                periode.add(Box.createHorizontalStrut(16));
                periode.add(Tema.labelIsian("Tanggal (laporan harian):"));
                periode.add(txtHari);
            }
            Kartu kartuPeriode = new Kartu(new BorderLayout()).isi(14, 24, 14, 24);
            kartuPeriode.add(periode, BorderLayout.CENTER);
            kartuPeriode.setAlignmentX(Component.LEFT_ALIGNMENT);
            isi.add(kartuPeriode);
            isi.add(Box.createVerticalStrut(14));
        }
        for (Def d : boleh) {
            isi.add(baris(d));
            isi.add(Box.createVerticalStrut(12));
        }

        JPanel pembungkus = new JPanel(new BorderLayout());
        pembungkus.setOpaque(false);
        pembungkus.add(isi, BorderLayout.NORTH);
        add(pembungkus, BorderLayout.CENTER);
    }

    private LocalDate dari() {
        return Validator.tanggal(txtDari, "Tanggal awal");
    }

    private LocalDate hari() {
        return Validator.tanggal(txtHari, "Tanggal laporan harian");
    }

    private LocalDate sampai() {
        return Validator.tanggal(txtSampai, "Tanggal akhir");
    }

    private JComponent baris(Def d) {
        JButton btnLihat = Tema.utama(new JButton("Tampilkan"));
        JButton btnPdf = Tema.sekunder(new JButton("Ekspor PDF"));
        JButton btnXlsx = Tema.sekunder(new JButton("Ekspor Excel"));
        btnLihat.setName("btnLihat_" + d.no());
        btnPdf.setName("btnPdf_" + d.no());
        btnXlsx.setName("btnXlsx_" + d.no());
        btnLihat.addActionListener(e -> aman(() -> LaporanJasper.tampilkan(this, d.sumber().get())));
        btnPdf.addActionListener(e -> aman(() -> {
            DataLaporan data = d.sumber().get();
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File(data.templat() + ".pdf"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                LaporanJasper.eksporPdf(data, fc.getSelectedFile());
                JOptionPane.showMessageDialog(this, "PDF disimpan:\n" + fc.getSelectedFile().getAbsolutePath(), "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }));
        btnXlsx.addActionListener(e -> aman(() -> {
            DataLaporan data = d.sumber().get();
            JFileChooser fc = new JFileChooser();
            fc.setSelectedFile(new File(data.templat() + ".xlsx"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                LaporanJasper.eksporXlsx(data, fc.getSelectedFile());
                JOptionPane.showMessageDialog(this, "Excel disimpan:\n" + fc.getSelectedFile().getAbsolutePath(), "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }));
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tombol.setOpaque(false);
        tombol.add(btnXlsx);
        tombol.add(btnPdf);
        tombol.add(btnLihat);
        JPanel teks = new JPanel(new GridLayout(2, 1, 0, 2));
        teks.setOpaque(false);
        teks.add(Tema.judulKartu(d.no() + ". " + d.judul()));
        teks.add(Tema.keterangan(d.keterangan() + (d.periode() || d.harian() ? "" : " (tanpa periode)")));
        Kartu k = new Kartu(new BorderLayout(12, 0)).isi(14, 24, 14, 24);
        k.add(teks, BorderLayout.CENTER);
        k.add(tombol, BorderLayout.EAST);
        k.setAlignmentX(Component.LEFT_ALIGNMENT);
        return k;
    }

    private void aman(Runnable r) {
        try {
            r.run();
        } catch (ValidationException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
            if (e.getFokus() != null) {
                e.getFokus().requestFocusInWindow();
            }
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void segarkan() {
        // daftar laporan dibentuk dari izin peran saat halaman dibuat; tidak ada data yang perlu dimuat ulang
    }
}
