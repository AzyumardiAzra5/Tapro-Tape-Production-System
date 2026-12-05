package com.tapro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/**
 * Kontrol halaman untuk tabel: info jumlah data, tombol halaman sebelumnya/berikutnya, nomor halaman,
 * dan pilihan jumlah baris per halaman. Pemotongan data dilakukan oleh pemakai lewat {@link #awal()} dan {@link #akhir()}.
 */
public class Paginasi extends JPanel {

    private static final Integer[] PILIHAN_UKURAN = {5, 10, 25, 50};

    private final Runnable saatBerubah;
    private final JLabel lblInfo = new JLabel();
    private final JPanel panelNomor = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
    private final JComboBox<Integer> cmbUkuran = new JComboBox<>(PILIHAN_UKURAN);
    private int total;
    private int halaman = 1;
    private int ukuran;

    public Paginasi(int ukuranAwal, Runnable saatBerubah) {
        super(new BorderLayout(12, 0));
        this.saatBerubah = saatBerubah;
        this.ukuran = ukuranAwal;
        setOpaque(false);
        setName("paginasi");

        lblInfo.setFont(Tema.reguler(13f));
        lblInfo.setForeground(Tema.TEKS_REDUP);
        lblInfo.setName("lblInfoHalaman");
        panelNomor.setOpaque(false);
        cmbUkuran.setSelectedItem(ukuranAwal);
        cmbUkuran.setName("cmbBarisPerHalaman");
        cmbUkuran.putClientProperty(FlatClientProperties.STYLE, "arc:10; padding:3,8,3,6");
        cmbUkuran.addActionListener(e -> {
            Integer baru = (Integer) cmbUkuran.getSelectedItem();
            if (baru != null && baru != ukuran) {
                ukuran = baru;
                halaman = 1;
                bangun();
                this.saatBerubah.run();
            }
        });

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        kanan.setOpaque(false);
        JLabel baris = new JLabel("Baris per halaman");
        baris.setFont(Tema.reguler(13f));
        baris.setForeground(Tema.TEKS_REDUP);
        kanan.add(baris);
        kanan.add(cmbUkuran);
        kanan.add(panelNomor);

        add(lblInfo, BorderLayout.WEST);
        add(kanan, BorderLayout.EAST);
        bangun();
    }

    /** Menetapkan jumlah seluruh data; halaman aktif dijaga agar tetap valid. */
    public void setTotal(int total) {
        this.total = total;
        halaman = Math.max(1, Math.min(halaman, jumlahHalaman()));
        bangun();
    }

    /** Kembali ke halaman pertama (dipakai setelah pencarian baru). */
    public void keAwal() {
        halaman = 1;
    }

    public int getUkuran() {
        return ukuran;
    }

    public int getHalaman() {
        return halaman;
    }

    public int jumlahHalaman() {
        return Math.max(1, (int) Math.ceil(total / (double) ukuran));
    }

    /** Indeks awal (inklusif) data pada halaman aktif. */
    public int awal() {
        return (halaman - 1) * ukuran;
    }

    /** Indeks akhir (eksklusif) data pada halaman aktif. */
    public int akhir() {
        return Math.min(total, awal() + ukuran);
    }

    /** Mengambil bagian daftar yang berada pada halaman aktif. */
    public <T> List<T> potong(List<T> semua) {
        setTotal(semua.size());
        return semua.subList(awal(), akhir());
    }

    private void pindah(int tujuan) {
        halaman = Math.max(1, Math.min(tujuan, jumlahHalaman()));
        bangun();
        saatBerubah.run();
    }

    private void bangun() {
        int n = jumlahHalaman();
        lblInfo.setText(total == 0 ? "Tidak ada data" : "Menampilkan " + (awal() + 1) + " - " + akhir() + " dari " + total + " data");
        panelNomor.removeAll();
        panelNomor.add(tombol("\u2039", halaman > 1, false, () -> pindah(halaman - 1), "btnHalamanSebelumnya"));
        for (int h : nomorTampil(n)) {
            if (h < 0) {
                JLabel titik = new JLabel("\u2026");
                titik.setForeground(Tema.TEKS_REDUP);
                panelNomor.add(titik);
            } else {
                final int tujuan = h;
                panelNomor.add(tombol(String.valueOf(h), true, h == halaman, () -> pindah(tujuan), "btnHalaman" + h));
            }
        }
        panelNomor.add(tombol("\u203A", halaman < n, false, () -> pindah(halaman + 1), "btnHalamanBerikutnya"));
        panelNomor.revalidate();
        panelNomor.repaint();
        repaint();
    }

    /** Nomor yang ditampilkan; -1 berarti titik-titik penghubung. */
    private List<Integer> nomorTampil(int n) {
        List<Integer> hasil = new ArrayList<>();
        if (n <= 7) {
            for (int i = 1; i <= n; i++) {
                hasil.add(i);
            }
            return hasil;
        }
        hasil.add(1);
        if (halaman > 4) {
            hasil.add(-1);
        }
        for (int i = Math.max(2, halaman - 1); i <= Math.min(n - 1, halaman + 1); i++) {
            hasil.add(i);
        }
        if (halaman < n - 3) {
            hasil.add(-1);
        }
        hasil.add(n);
        return hasil;
    }

    private JButton tombol(String teks, boolean aktif, boolean terpilih, Runnable aksi, String nama) {
        JButton b = new JButton(teks);
        b.setName(nama);
        b.setFocusable(false);
        b.setEnabled(aktif);
        b.setCursor(aktif ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
        b.setFont(Tema.semi(13.5f));
        b.setPreferredSize(new Dimension(38, 36));
        String gaya = terpilih
                ? "background:#D8A25E; foreground:#1E1409; borderWidth:0; arc:10; focusWidth:0; margin:0,0,0,0; disabledBackground:#D8A25E; disabledText:#1E1409"
                : "background:#FFFFFF; foreground:#16171D; borderColor:#D5D8DF; hoverBorderColor:#D8A25E; hoverBackground:#FBF7F0;"
                + "borderWidth:1; arc:10; focusWidth:0; margin:0,0,0,0; disabledBackground:#F6F7FA; disabledBorderColor:#E3E5EB; disabledText:#B5B9C4";
        b.putClientProperty(FlatClientProperties.STYLE, gaya);
        b.addActionListener(e -> aksi.run());
        return b;
    }
}
