package com.tapro.view;

import com.tapro.dao.StokDao;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.Format;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/**
 * Halaman Stok (KF-12): tab Bahan Baku dan Produk Jadi, dibaca dari view stok.

 */
public class FrmStok extends JPanel implements Segarkan {

    private final StokDao dao = new StokDao();
    private final KartuTabelBaca tabBahan;
    private final KartuTabelBaca tabProduk;

    public FrmStok() {
        super(new BorderLayout());
        setBackground(Tema.LATAR);
        setName("halamanStok");

        tabBahan = new KartuTabelBaca("Stok Bahan Baku", "Cari bahan baku...",
                new String[]{"Nama Bahan", "Satuan", "Stok Saat Ini", "Stok Minimum", "Status"}, 4, new int[]{2, 3},
                kata -> {
                    List<Object[]> baris = new ArrayList<>();
                    for (StokDao.StokBahan b : dao.bahan(kata)) {
                        baris.add(new Object[]{b.nama(), b.satuan(), Format.angka(b.stok()), Format.angka(b.minimum()),
                                b.menipis() ? "menipis" : "aman"});
                    }
                    return baris;
                });
        tabProduk = new KartuTabelBaca("Stok Produk Jadi", "Cari produk...",
                new String[]{"Nama Produk", "Satuan", "Stok Saat Ini", "Status"}, 3, new int[]{2},
                kata -> {
                    List<Object[]> baris = new ArrayList<>();
                    for (StokDao.StokProdukJadi p : dao.produk(kata)) {
                        boolean habis = p.stok().signum() <= 0;
                        baris.add(new Object[]{p.nama(), p.satuan(), Format.angka(p.stok()), habis ? "habis" : "tersedia"});
                    }
                    return baris;
                });

        JTabbedPane tab = new JTabbedPane();
        tab.setName("tabStok");
        tab.addTab("Bahan Baku", bungkus(tabBahan));
        tab.addTab("Produk Jadi", bungkus(tabProduk));
        add(tab, BorderLayout.CENTER);
    }

    private static JPanel bungkus(JComponent isi) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Tema.LATAR);
        p.setBorder(BorderFactory.createEmptyBorder(18, 28, 24, 28));
        p.add(isi, BorderLayout.NORTH);
        return p;
    }

    @Override
    public void segarkan() {
        tabBahan.segarkan();
        tabProduk.segarkan();
    }
}
